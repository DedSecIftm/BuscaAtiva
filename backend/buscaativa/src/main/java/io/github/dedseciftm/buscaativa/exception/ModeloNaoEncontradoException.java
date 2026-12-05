package io.github.dedseciftm.buscaativa.exception;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class ModeloNaoEncontradoException extends ErrorResponseException {

	public ModeloNaoEncontradoException(UUID id) {
		super(HttpStatus.NOT_FOUND,
				ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Modelo de mensagem não encontrado: " + id), null);
	}

}
