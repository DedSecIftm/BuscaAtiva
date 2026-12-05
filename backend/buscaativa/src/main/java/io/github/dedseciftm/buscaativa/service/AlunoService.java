package io.github.dedseciftm.buscaativa.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.dedseciftm.buscaativa.dto.AlunoAtualizacaoRequest;
import io.github.dedseciftm.buscaativa.dto.AlunoRequest;
import io.github.dedseciftm.buscaativa.dto.AlunoResponse;
import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.exception.AlunoJaExisteException;
import io.github.dedseciftm.buscaativa.exception.AlunoNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.TurmaNaoEncontradaException;
import io.github.dedseciftm.buscaativa.fila.PendenciaService;
import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository.ContagemPorAluno;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consulta e manutenção de alunos. Eles chegam em massa pela importação, mas também podem ser cadastrados e editados
 * à mão. Em vez de excluir, o aluno é inativado, para não perder o histórico de frequências e responsáveis.
 */
@Service
@Transactional(readOnly = true)
public class AlunoService {

	private final AlunoRepository repository;
	private final ResponsavelRepository responsaveis;
	private final TurmaRepository turmas;
	private final PendenciaService pendencias;

	public AlunoService(AlunoRepository repository, ResponsavelRepository responsaveis, TurmaRepository turmas,
			PendenciaService pendencias) {
		this.turmas = turmas;
		this.pendencias = pendencias;
		this.repository = repository;
		this.responsaveis = responsaveis;
	}

	/** Lista todos os alunos ou, se {@code idTurma} for informado, só os da turma. */
	public List<AlunoResponse> listar(String idTurma) {
		boolean todos = idTurma == null || idTurma.isBlank();
		List<Aluno> alunos = todos ? repository.findAllByOrderByNomeAsc()
				: repository.findAllByTurmaIdTurmaOrderByNomeAsc(idTurma);
		List<ContagemPorAluno> contagens = todos ? responsaveis.contarPorAluno()
				: responsaveis.contarPorAlunoDaTurma(idTurma);

		Map<String, Long> totais = new HashMap<>();
		contagens.forEach(c -> totais.put(c.getIdDoAluno(), c.getTotal()));
		return alunos.stream().map(a -> AlunoResponse.de(a, totais.getOrDefault(a.getIdDoAluno(), 0L))).toList();
	}

	/**
	 * Uma página de alunos, ordenada por nome. Todos os filtros são opcionais: turma, situação ({@code ativos},
	 * {@code inativos} ou {@code todos}; o padrão é todos) e um trecho do nome ou da matrícula.
	 */
	public Pagina<AlunoResponse> pesquisar(String idTurma, String situacao, String busca, Integer pagina,
			Integer tamanho) {
		Boolean ativo = switch (situacao == null ? "" : situacao.trim().toLowerCase()) {
			case "ativos" -> true;
			case "inativos" -> false;
			default -> null;
		};
		var resultado = repository.pesquisar(idTurma == null ? "" : idTurma.trim(), ativo, padrao(busca),
				Pagina.solicitar(pagina, tamanho));

		Map<String, Long> totais = new HashMap<>();
		if (!resultado.isEmpty()) {
			responsaveis.contarDosAlunos(resultado.map(Aluno::getIdDoAluno).toList())
				.forEach(c -> totais.put(c.getIdDoAluno(), c.getTotal()));
		}
		return Pagina.de(resultado, a -> AlunoResponse.de(a, totais.getOrDefault(a.getIdDoAluno(), 0L)));
	}

	// Trecho em minúsculas, com % e _ escapados para valerem como texto comum no LIKE.
	private static String padrao(String busca) {
		if (busca == null || busca.isBlank()) {
			return "";
		}
		var texto = busca.trim().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		return "%" + texto + "%";
	}

	public AlunoResponse buscar(String id) {
		var aluno = repository.findById(id).orElseThrow(() -> new AlunoNaoEncontradoException(id));
		return AlunoResponse.de(aluno, responsaveis.countByAlunoIdDoAluno(id));
	}

	@Transactional
	public AlunoResponse criar(AlunoRequest dados) {
		var id = dados.idDoAluno().trim();
		if (repository.existsById(id)) {
			throw new AlunoJaExisteException(id);
		}
		var turma = turmas.findById(dados.idTurma().trim())
			.orElseThrow(() -> new TurmaNaoEncontradaException(dados.idTurma()));
		var aluno = repository.saveAndFlush(new Aluno(id, turma, dados.nome().trim()));
		return AlunoResponse.de(aluno, 0);
	}

	@Transactional
	public AlunoResponse atualizar(String id, AlunoAtualizacaoRequest dados) {
		var aluno = repository.findById(id).orElseThrow(() -> new AlunoNaoEncontradoException(id));
		aluno.setTurma(turmas.findById(dados.idTurma().trim())
			.orElseThrow(() -> new TurmaNaoEncontradaException(dados.idTurma())));
		aluno.setNome(dados.nome().trim());
		return AlunoResponse.de(aluno, responsaveis.countByAlunoIdDoAluno(id));
	}

	/** Tira o aluno das filas e das próximas importações de envio; o histórico fica guardado. */
	@Transactional
	public AlunoResponse inativar(String id) {
		var aluno = repository.findById(id).orElseThrow(() -> new AlunoNaoEncontradoException(id));
		aluno.setAtivo(false);
		pendencias.removerDoAluno(id);
		return AlunoResponse.de(aluno, responsaveis.countByAlunoIdDoAluno(id));
	}

	@Transactional
	public AlunoResponse reativar(String id) {
		var aluno = repository.findById(id).orElseThrow(() -> new AlunoNaoEncontradoException(id));
		aluno.setAtivo(true);
		return AlunoResponse.de(aluno, responsaveis.countByAlunoIdDoAluno(id));
	}

}
