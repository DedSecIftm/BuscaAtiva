package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class RegraDuplicadaException extends ErrorResponseException {

	public RegraDuplicadaException(String nome) {
		super(HttpStatus.CONFLICT,
				ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Já existe uma regra chamada \"" + nome + "\"."), null);
	}

}
