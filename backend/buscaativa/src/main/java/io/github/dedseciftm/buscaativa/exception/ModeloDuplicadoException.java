package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ModeloDuplicadoException extends ErrorResponseException {

	public ModeloDuplicadoException(String titulo) {
		super(HttpStatus.CONFLICT, ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Já existe um modelo chamado \"" + titulo + "\" para essa regra."), null);
	}

}
