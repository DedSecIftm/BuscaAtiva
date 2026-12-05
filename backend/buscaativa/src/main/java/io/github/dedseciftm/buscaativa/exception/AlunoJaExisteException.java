package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class AlunoJaExisteException extends ErrorResponseException {

	public AlunoJaExisteException(String id) {
		super(HttpStatus.CONFLICT,
				ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Já existe um aluno com a matrícula " + id + "."),
				null);
	}

}
