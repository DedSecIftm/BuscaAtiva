package io.github.dedseciftm.buscaativa.importacao;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** Dados da importação inválidos (como o período), respondidos com 400 e a mensagem em {@code detail}. */
public class ImportacaoInvalidaException extends ErrorResponseException {

	public ImportacaoInvalidaException(String detalhe) {
		super(HttpStatus.BAD_REQUEST, ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalhe), null);
	}

}
