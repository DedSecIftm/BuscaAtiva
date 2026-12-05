package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class TurmaJaExisteException extends ErrorResponseException {

	public TurmaJaExisteException(String id) {
		super(HttpStatus.CONFLICT,
				ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Já existe uma turma com o código " + id + "."),
				null);
	}

}
