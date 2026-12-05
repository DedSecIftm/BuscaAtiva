package io.github.dedseciftm.buscaativa.service;

import java.util.List;

import io.github.dedseciftm.buscaativa.dto.TurmaRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaResponse;
import io.github.dedseciftm.buscaativa.exception.TurmaJaExisteException;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta e cadastro de turmas. Elas também entram pela importação da planilha. */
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

	@Transactional
	public TurmaResponse criar(TurmaRequest dados) {
		var id = dados.idTurma().trim();
		if (repository.existsById(id)) {
			throw new TurmaJaExisteException(id);
		}
		var tipo = dados.tipoEnsino() == null || dados.tipoEnsino().isBlank() ? null : dados.tipoEnsino().trim();
		return TurmaResponse.de(repository
			.saveAndFlush(new Turma(id, dados.ano(), dados.nivelEscolar(), tipo, dados.periodo())));
	}

}
