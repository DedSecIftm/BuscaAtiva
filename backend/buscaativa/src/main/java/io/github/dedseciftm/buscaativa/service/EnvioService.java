package io.github.dedseciftm.buscaativa.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.comunicacao.EnvioEmSegundoPlano;
import io.github.dedseciftm.buscaativa.dto.AndamentoDoEnvioResponse;
import io.github.dedseciftm.buscaativa.fila.PendenciaService;
import io.github.dedseciftm.buscaativa.dto.ConfirmacaoDeEnvioRequest;
import io.github.dedseciftm.buscaativa.dto.ConfirmacaoDeEnvioResponse;
import io.github.dedseciftm.buscaativa.dto.ConfirmacaoDeEnvioResponse.Ignorado;
import io.github.dedseciftm.buscaativa.dto.IrregularResponse;
import io.github.dedseciftm.buscaativa.dto.IrregularResponse.RegraDoAluno;
import io.github.dedseciftm.buscaativa.dto.IrregularesResponse;
import io.github.dedseciftm.buscaativa.dto.IrregularesResponse.ImportacaoConsultada;
import io.github.dedseciftm.buscaativa.dto.PreviaDoAluno;
import io.github.dedseciftm.buscaativa.exception.AlunoNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.ModeloNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.PersonalizacaoImpossivelException;
import io.github.dedseciftm.buscaativa.model.Importacao;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.FrequenciaImportadaRepository;
import io.github.dedseciftm.buscaativa.repository.ImportacaoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/**
 * Prepara o envio: identifica os alunos irregulares, mostra a prévia da mensagem de cada um e, quando o usuário
 * confirma, registra as mensagens (PENDENTE) para o responsável. Quem não tem responsável fica de fora.
 *
 * <p>
 * A planilha traz só o total de faltas do período, sem o dia de cada uma. Por isso um aluno é irregular numa regra
 * quando o total de faltas da importação alcança a quantidade da regra; isso vale tanto para "faltas seguidas" quanto
 * para "faltas no período", que não podem ser conferidas dia a dia.
 */
@Service
@Transactional(readOnly = true)
public class EnvioService {

	private final ImportacaoRepository importacoes;
	private final FrequenciaImportadaRepository frequencias;
	private final RegraRepository regras;
	private final ResponsavelRepository responsaveis;
	private final AlunoRepository alunos;
	private final ModeloMensagemRepository modelos;
	private final MensagemRepository mensagens;
	private final PersonalizacaoService personalizacao;
	private final EnvioEmSegundoPlano envioEmSegundoPlano;
	private final PendenciaService pendencias;

	public EnvioService(ImportacaoRepository importacoes, FrequenciaImportadaRepository frequencias,
			RegraRepository regras, ResponsavelRepository responsaveis, AlunoRepository alunos,
			ModeloMensagemRepository modelos, MensagemRepository mensagens, PersonalizacaoService personalizacao,
			EnvioEmSegundoPlano envioEmSegundoPlano, PendenciaService pendencias) {
		this.importacoes = importacoes;
		this.frequencias = frequencias;
		this.regras = regras;
		this.responsaveis = responsaveis;
		this.alunos = alunos;
		this.modelos = modelos;
		this.mensagens = mensagens;
		this.personalizacao = personalizacao;
		this.envioEmSegundoPlano = envioEmSegundoPlano;
		this.pendencias = pendencias;
	}

	/** Alunos da fila de envio da importação informada ou, sem ela, da mais recente, que se enquadram em alguma regra ativa. */
	public IrregularesResponse irregulares(UUID idImportacao) {
		Importacao importacao = idImportacao == null
				? importacoes.findAllByOrderByDataHoraDesc().stream().findFirst().orElse(null)
				: importacoes.findById(idImportacao)
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Importação não encontrada."));
		if (importacao == null) {
			return new IrregularesResponse(null, List.of());
		}

		var regrasAtivas = regras.findAllByOrderByCriadoEmAsc().stream().filter(RegraIrregularidade::isAtiva).toList();
		Map<String, Long> totais = new HashMap<>();
		responsaveis.contarPorAluno().forEach(c -> totais.put(c.getIdDoAluno(), c.getTotal()));

		var lista = new ArrayList<IrregularResponse>();
		// Só entra quem está na fila: processado, com falha ou retirado da fila sai da lista, e volta se for reenfileirado.
		var naFila = pendencias.idsNaFila();
		for (var f : frequencias.doEnvio(importacao.getId())) {
			if (!naFila.contains(f.getAluno().getIdDoAluno())) {
				continue;
			}
			var enquadradas = regrasAtivas.stream()
				.filter(r -> f.getFaltas() >= r.getQuantidadeFaltas())
				.map(r -> new RegraDoAluno(r.getId(), r.getNome()))
				.toList();
			// Sem nenhuma regra ativa, todos os alunos da fila entram (com a lista de regras vazia).
			if (regrasAtivas.isEmpty() || !enquadradas.isEmpty()) {
				var aluno = f.getAluno();
				lista.add(new IrregularResponse(aluno.getIdDoAluno(), aluno.getNome(), aluno.getTurma().getIdTurma(),
						f.getFaltas(), f.getPercentualPresenca(), enquadradas,
						totais.getOrDefault(aluno.getIdDoAluno(), 0L)));
			}
		}
		lista.sort(Comparator.comparingInt(IrregularResponse::faltas).reversed().thenComparing(IrregularResponse::nome));
		return new IrregularesResponse(new ImportacaoConsultada(importacao.getId(), importacao.getDataHora(),
				importacao.getNomeArquivo(), importacao.getPeriodoInicio(), importacao.getPeriodoFim()), lista);
	}

	/** Mensagem de cada aluno selecionado, para revisão. Nada é gravado. */
	public List<PreviaDoAluno> previas(UUID idModelo, List<String> idsDosAlunos) {
		var modelo = modelos.findWithRegraById(idModelo).orElseThrow(() -> new ModeloNaoEncontradoException(idModelo));
		var comResponsavel = idsComResponsavel();

		var resultado = new ArrayList<PreviaDoAluno>();
		for (var id : new java.util.LinkedHashSet<>(idsDosAlunos)) {
			var aluno = alunos.findById(id).orElse(null);
			if (aluno == null) {
				resultado.add(new PreviaDoAluno(id, id, null, false, "Aluno não encontrado."));
			}
			else if (!comResponsavel.contains(id)) {
				resultado.add(new PreviaDoAluno(id, aluno.getNome(), null, true, "Sem responsável cadastrado."));
			}
			else {
				try {
					resultado.add(new PreviaDoAluno(id, aluno.getNome(), personalizacao.personalizar(modelo, id), false, null));
				}
				catch (PersonalizacaoImpossivelException ex) {
					resultado.add(new PreviaDoAluno(id, aluno.getNome(), null, false, ex.getBody().getDetail()));
				}
			}
		}
		return resultado;
	}

	/**
	 * Registra as mensagens autorizadas pelo usuário. O texto vem da revisão feita por ele, então é gravado como está.
	 * Alunos inativos, sem responsável ou repetidos ficam de fora e voltam na resposta com o motivo.
	 */
	@Transactional
	public ConfirmacaoDeEnvioResponse confirmar(ConfirmacaoDeEnvioRequest dados) {
		var modelo = modelos.findWithRegraById(dados.idModelo())
			.orElseThrow(() -> new ModeloNaoEncontradoException(dados.idModelo()));
		if (!modelo.isAtivo()) {
			throw new PersonalizacaoImpossivelException("O modelo \"" + modelo.getTitulo() + "\" está desativado.");
		}
		var comResponsavel = idsComResponsavel();

		var criar = new ArrayList<Mensagem>();
		var ignorados = new ArrayList<Ignorado>();
		var vistos = new HashSet<String>();
		for (var item : dados.itens()) {
			var id = item.idDoAluno();
			var aluno = alunos.findById(id).orElseThrow(() -> new AlunoNaoEncontradoException(id));
			if (!vistos.add(id)) {
				ignorados.add(new Ignorado(id, "Aluno repetido na lista."));
			}
			else if (!aluno.isAtivo()) {
				ignorados.add(new Ignorado(id, "Aluno inativo."));
			}
			else if (!comResponsavel.contains(id)) {
				ignorados.add(new Ignorado(id, "Sem responsável cadastrado."));
			}
			else {
				var destinatario = responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc(id).stream().findFirst().orElse(null);
				criar.add(new Mensagem(aluno, modelo.getRegra(), item.conteudo().trim(), destinatario));
			}
		}
		var salvas = mensagens.saveAll(criar);
		var ids = salvas.stream().map(Mensagem::getId).toList();
		// Confirmar é a autorização do usuário: depois que a transação grava, só estas mensagens entram na fila de envio.
		enviarDepoisDeGravar(ids);
		return new ConfirmacaoDeEnvioResponse(criar.size(), ids, ignorados);
	}

	/** Situação atual das mensagens informadas: contagem por status e as que tiveram problema. */
	public AndamentoDoEnvioResponse andamento(List<UUID> ids) {
		var lista = mensagens.buscarComAluno(ids);
		int[] contagem = new int[StatusMensagem.values().length];
		var comProblema = new ArrayList<AndamentoDoEnvioResponse.ComProblema>();
		var idsPendentes = new ArrayList<UUID>();
		for (var m : lista) {
			contagem[m.getStatus().ordinal()]++;
			if (m.getStatus() == StatusMensagem.PENDENTE) {
				idsPendentes.add(m.getId());
			}
			boolean falhou = m.getStatus() == StatusMensagem.FALHA;
			boolean paradaComErro = m.getStatus() == StatusMensagem.PENDENTE && m.getErroDeEnvio() != null;
			if (falhou || paradaComErro) {
				comProblema.add(new AndamentoDoEnvioResponse.ComProblema(m.getId(), m.getAluno().getIdDoAluno(),
						m.getAluno().getNome(), m.getStatus(), m.getErroDeEnvio(), m.getTentativasDeEnvio()));
			}
		}
		comProblema.sort(Comparator.comparing(AndamentoDoEnvioResponse.ComProblema::nomeDoAluno));
		int pendentes = contagem[StatusMensagem.PENDENTE.ordinal()];
		return new AndamentoDoEnvioResponse(lista.size(), pendentes, contagem[StatusMensagem.ENVIADA.ordinal()],
				contagem[StatusMensagem.ENTREGUE.ordinal()], contagem[StatusMensagem.FALHA.ordinal()],
				contagem[StatusMensagem.CANCELADA.ordinal()], pendentes == 0, comProblema, idsPendentes);
	}

	private void enviarDepoisDeGravar(List<UUID> ids) {
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					envioEmSegundoPlano.enviar(ids);
				}
			});
		}
		else {
			envioEmSegundoPlano.enviar(ids);
		}
	}

	private HashSet<String> idsComResponsavel() {
		var ids = new HashSet<String>();
		responsaveis.contarPorAluno().forEach(c -> ids.add(c.getIdDoAluno()));
		return ids;
	}

}
