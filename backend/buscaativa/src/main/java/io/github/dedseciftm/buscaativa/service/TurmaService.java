package io.github.dedseciftm.buscaativa.service;

import java.util.List;

import io.github.dedseciftm.buscaativa.dto.TurmaAtualizacaoRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaResponse;
import io.github.dedseciftm.buscaativa.exception.TurmaComAlunosException;
import io.github.dedseciftm.buscaativa.exception.TurmaJaExisteException;
import io.github.dedseciftm.buscaativa.exception.TurmaNaoEncontradaException;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta, cadastro, edição e exclusão de turmas. Elas também entram pela importação da planilha. */
@Service
@Transactional(readOnly = true)
public class TurmaService {

	private final TurmaRepository repository;

	public TurmaService(TurmaRepository repository) {
		this.repository = repository;
	}

	public List<TurmaResponse> listar() {
		return repository.findAllByOrderByIdTurmaAsc().stream().map(TurmaResponse::de).toList();
	}

	public TurmaResponse buscar(String id) {
		return TurmaResponse.de(encontrar(id));
	}

	@Transactional
	public TurmaResponse criar(TurmaRequest dados) {
		var id = dados.idTurma().trim();
		if (repository.existsById(id)) {
			throw new TurmaJaExisteException(id);
		}
		return TurmaResponse.de(repository
			.saveAndFlush(new Turma(id, dados.ano(), dados.nivelEscolar(), limpar(dados.tipoEnsino()), dados.periodo())));
	}

	@Transactional
	public TurmaResponse atualizar(String id, TurmaAtualizacaoRequest dados) {
		var turma = encontrar(id);
		turma.setAno(dados.ano());
		turma.setNivelEscolar(dados.nivelEscolar());
		turma.setTipoEnsino(limpar(dados.tipoEnsino()));
		turma.setPeriodo(dados.periodo());
		return TurmaResponse.de(repository.saveAndFlush(turma));
	}

	/** Só exclui turma vazia: os alunos (e o histórico de frequência e mensagens deles) dependem da turma. */
	@Transactional
	public void excluir(String id) {
		var turma = encontrar(id);
		var alunos = repository.contarAlunos(turma.getIdTurma());
		if (alunos > 0) {
			throw new TurmaComAlunosException(turma.getIdTurma(), alunos);
		}
		repository.delete(turma);
		repository.flush();
	}

	private Turma encontrar(String id) {
		return repository.findById(id).orElseThrow(() -> new TurmaNaoEncontradaException(id));
	}

	private static String limpar(String tipoEnsino) {
		return tipoEnsino == null || tipoEnsino.isBlank() ? null : tipoEnsino.trim();
	}

}
