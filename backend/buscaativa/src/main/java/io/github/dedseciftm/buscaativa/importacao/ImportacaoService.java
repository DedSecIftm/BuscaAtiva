package io.github.dedseciftm.buscaativa.importacao;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.github.dedseciftm.buscaativa.fila.DadosDaPendencia;
import io.github.dedseciftm.buscaativa.fila.PendenciaService;
import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.ErroDaImportacao;
import io.github.dedseciftm.buscaativa.model.FrequenciaImportada;
import io.github.dedseciftm.buscaativa.model.Importacao;
import io.github.dedseciftm.buscaativa.model.TipoDeErro;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.ErroDaImportacaoRepository;
import io.github.dedseciftm.buscaativa.repository.FrequenciaImportadaRepository;
import io.github.dedseciftm.buscaativa.repository.ImportacaoRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Importa a planilha de frequências: cria ou atualiza turmas e alunos, grava a frequência de cada aluno no período
 * informado e registra a importação com os erros encontrados.
 *
 * <p>
 * Reimportar o mesmo arquivo não duplica turmas nem alunos (cada importação tem as próprias frequências). Um aluno
 * repetido no mesmo arquivo vale pela última linha; as anteriores ficam registradas como duplicadas.
 */
@Service
public class ImportacaoService {

	private static final int TAMANHO_DO_LOTE = 1000;

	private final LeitorDePlanilha leitor;
	private final TurmaRepository turmas;
	private final AlunoRepository alunos;
	private final ImportacaoRepository importacoes;
	private final FrequenciaImportadaRepository frequencias;
	private final ErroDaImportacaoRepository erros;
	private final Clock relogio;
	private final EntityManager entityManager;
	private final ResponsavelRepository responsaveis;
	private final PendenciaService pendencias;

	public ImportacaoService(LeitorDePlanilha leitor, TurmaRepository turmas, AlunoRepository alunos,
			ImportacaoRepository importacoes, FrequenciaImportadaRepository frequencias,
			ErroDaImportacaoRepository erros, ResponsavelRepository responsaveis, Clock relogio,
			EntityManager entityManager, PendenciaService pendencias) {
		this.pendencias = pendencias;
		this.entityManager = entityManager;
		this.responsaveis = responsaveis;
		this.leitor = leitor;
		this.turmas = turmas;
		this.alunos = alunos;
		this.importacoes = importacoes;
		this.frequencias = frequencias;
		this.erros = erros;
		this.relogio = relogio;
	}

	@Transactional
	public ResultadoDaImportacao importar(InputStream arquivo, String nomeArquivo, LocalDate inicio, LocalDate fim,
			String usuario) throws IOException {
		validarPeriodo(inicio, fim);
		var lido = leitor.ler(arquivo);

		// Duplicados: a última linha de cada aluno vale; as anteriores viram aviso. O LinkedHashMap mantém a ordem.
		Map<String, LinhaDaPlanilha> linhaPorAluno = new LinkedHashMap<>();
		var errosDasLinhas = new ArrayList<>(lido.erros());
		for (var linha : lido.linhas()) {
			var anterior = linhaPorAluno.put(linha.idDoAluno(), linha);
			if (anterior != null) {
				errosDasLinhas.add(new ErroDeLinha(anterior.numeroDaLinha(), TipoDeErro.DUPLICADA,
						"ID SIMADE " + linha.idDoAluno() + " aparece de novo na linha " + linha.numeroDaLinha()
								+ "; vale a última ocorrência"));
			}
		}
		var validas = linhaPorAluno.values();

		// Reaproveita a contagem agrupada que a listagem de alunos já usa. Roda antes das inserções, de propósito.
		Set<String> comResponsavel = responsaveis.contarPorAluno()
			.stream()
			.map(ResponsavelRepository.ContagemPorAluno::getIdDoAluno)
			.collect(Collectors.toSet());

		// Uma consulta para todas as turmas e outra para todos os alunos do arquivo, em vez de uma por linha.
		var idsDasTurmas = validas.stream().map(l -> l.turma().idTurma()).collect(Collectors.toSet());
		Map<String, Turma> turmasPorId = new HashMap<>();
		emLotes(idsDasTurmas, lote -> turmas.findAllById(lote).forEach(t -> turmasPorId.put(t.getIdTurma(), t)));
		Map<String, Aluno> alunosPorId = new HashMap<>();
		emLotes(linhaPorAluno.keySet(),
				lote -> alunos.findAllById(lote).forEach(a -> alunosPorId.put(a.getIdDoAluno(), a)));

		var turmasNovas = new ArrayList<Turma>();
		var alunosNovos = new ArrayList<Aluno>();
		int atualizados = 0;
		for (var linha : validas) {
			var dados = linha.turma();
			Turma turma = turmasPorId.get(dados.idTurma());
			if (turma == null) {
				turma = new Turma(dados.idTurma(), dados.ano(), dados.nivelEscolar(), dados.tipoEnsino(), null);
				turmasPorId.put(dados.idTurma(), turma);
				turmasNovas.add(turma);
			}
			else {
				turma.setAno(dados.ano());
				turma.setNivelEscolar(dados.nivelEscolar());
				turma.setTipoEnsino(dados.tipoEnsino());
			}

			Aluno aluno = alunosPorId.get(linha.idDoAluno());
			if (aluno == null) {
				alunosNovos.add(new Aluno(linha.idDoAluno(), turma, linha.nome()));
			}
			else {
				aluno.setNome(linha.nome());
				aluno.setTurma(turma);
				atualizados++;
			}
		}

		// Turmas e alunos têm o id vindo da planilha, então o saveAll do Spring Data não sabe que são novos e faz um
		// merge, com um SELECT para cada um. Aqui já se sabe que não existem: o persist grava direto, em lote.
		turmasNovas.forEach(entityManager::persist);
		alunosNovos.forEach(entityManager::persist);
		alunosNovos.forEach(a -> alunosPorId.put(a.getIdDoAluno(), a));
		var idsDosNovos = alunosNovos.stream().map(Aluno::getIdDoAluno).collect(Collectors.toSet());

		// Direciona cada aluno para a fila de envio ou para a de espera por responsável. Alunos inativos ficam de fora.
		pendencias.registrar(validas.stream()
			.filter(l -> alunosPorId.get(l.idDoAluno()).isAtivo())
			.map(l -> new DadosDaPendencia(alunosPorId.get(l.idDoAluno()), l.faltas(), l.percentualPresenca()))
			.toList(), comResponsavel);

		var importacao = importacoes.save(new Importacao(Instant.now(relogio), inicio, fim,
				limitar(nomeArquivo, Importacao.NOME_ARQUIVO_MAX), usuario));

		frequencias.saveAll(validas.stream()
			.map(l -> new FrequenciaImportada(importacao, alunosPorId.get(l.idDoAluno()), l.numeroDaLinha(),
					l.percentualPresenca(), l.faltas(), idsDosNovos.contains(l.idDoAluno())))
			.toList());

		errosDasLinhas.sort(Comparator.comparingInt(ErroDeLinha::linha));
		erros.saveAll(errosDasLinhas.stream()
			.map(e -> new ErroDaImportacao(importacao, e.linha(), e.tipo(), e.mensagem()))
			.toList());

		// Novos e sem responsável saem da memória. Consultar o banco aqui, na mesma transação das milhares de inserções,
		// faz o PostgreSQL planejar sem estatísticas das linhas novas: com 35 mil alunos levava mais de um minuto.
		var novos = paraORelatorio(validas.stream().filter(l -> idsDosNovos.contains(l.idDoAluno())));
		var semResponsavel = paraORelatorio(validas.stream().filter(l -> !comResponsavel.contains(l.idDoAluno())));
		int duplicadas = (int) errosDasLinhas.stream().filter(e -> e.tipo() == TipoDeErro.DUPLICADA).count();
		importacao.registrarTotais(lido.linhas().size() + lido.erros().size(), validas.size(), lido.erros().size(),
				duplicadas, turmasNovas.size(), alunosNovos.size(), atualizados, semResponsavel.size());

		return relatorio(importacao, errosDasLinhas, novos, semResponsavel);
	}

	private static List<AlunoDoRelatorio> paraORelatorio(Stream<LinhaDaPlanilha> linhas) {
		return linhas.map(l -> new AlunoDoRelatorio(l.idDoAluno(), l.nome(), l.turma().idTurma()))
			.sorted(Comparator.comparing(AlunoDoRelatorio::nome))
			.toList();
	}

	@Transactional(readOnly = true)
	public List<ResumoDaImportacao> listar() {
		return importacoes.findAllByOrderByDataHoraDesc().stream().map(ResumoDaImportacao::de).toList();
	}

	@Transactional(readOnly = true)
	public ResultadoDaImportacao buscar(UUID id) {
		var importacao = importacoes.findById(id)
			.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Importação não encontrada."));
		var errosDaImportacao = erros.findAllByImportacaoIdOrderByNumeroDaLinhaAsc(id)
			.stream()
			.map(ErroDeLinha::de)
			.toList();
		return relatorio(importacao, errosDaImportacao, frequencias.alunosNovos(id),
				frequencias.alunosSemResponsavel(id));
	}

	/**
	 * A planilha não traz datas, então o período a que a frequência se refere é informado na importação. Não pode
	 * terminar no futuro: a frequência é de dias que já passaram.
	 */
	private void validarPeriodo(LocalDate inicio, LocalDate fim) {
		if (inicio == null || fim == null) {
			throw new ImportacaoInvalidaException("Informe o período da frequência (data de início e de fim).");
		}
		if (inicio.isAfter(fim)) {
			throw new ImportacaoInvalidaException("A data de início do período deve ser anterior ou igual à de fim.");
		}
		if (fim.isAfter(LocalDate.now(relogio))) {
			throw new ImportacaoInvalidaException("O período não pode terminar no futuro.");
		}
	}

	private static ResultadoDaImportacao relatorio(Importacao i, List<ErroDeLinha> errosDaImportacao,
			List<AlunoDoRelatorio> novos, List<AlunoDoRelatorio> semResponsavel) {
		return new ResultadoDaImportacao(i.getId(), i.getDataHora(), i.getNomeArquivo(), i.getUsuario(),
				i.getPeriodoInicio(), i.getPeriodoFim(), i.getTotalDeLinhas(), i.getLinhasValidas(),
				i.getLinhasComErro(), i.getLinhasDuplicadas(), i.getTurmasCriadas(), i.getAlunosCriados(),
				i.getAlunosAtualizados(), semResponsavel.size(), List.copyOf(errosDaImportacao), novos,
				semResponsavel);
	}

	/**
	 * O PostgreSQL aceita no máximo 32.767 parâmetros por consulta, e findAllById manda um por id. Em lotes de 1.000,
	 * planilhas com dezenas de milhares de alunos continuam funcionando com poucas consultas.
	 */
	private static void emLotes(Collection<String> ids, Consumer<List<String>> acao) {
		var lista = List.copyOf(ids);
		for (int i = 0; i < lista.size(); i += TAMANHO_DO_LOTE) {
			acao.accept(lista.subList(i, Math.min(i + TAMANHO_DO_LOTE, lista.size())));
		}
	}

	private static String limitar(String texto, int maximo) {
		if (texto == null || texto.isBlank()) {
			return "planilha.xlsx";
		}
		return texto.length() > maximo ? texto.substring(0, maximo) : texto;
	}

}
