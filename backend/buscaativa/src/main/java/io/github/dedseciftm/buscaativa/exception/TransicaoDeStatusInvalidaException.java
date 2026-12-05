package io.github.dedseciftm.buscaativa.exception;

import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class TransicaoDeStatusInvalidaException extends ErrorResponseException {

	public TransicaoDeStatusInvalidaException(StatusMensagem atual, StatusMensagem novo) {
		super(HttpStatus.CONFLICT, ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
				"Uma mensagem " + atual + " não pode passar para " + novo + "."), null);
	}

}
