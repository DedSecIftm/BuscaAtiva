package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/** O modelo não pode ser preenchido para esse aluno (falta responsável ou frequência, modelo inativo...). */
public class PersonalizacaoImpossivelException extends ErrorResponseException {

	public PersonalizacaoImpossivelException(String motivo) {
		super(HttpStatus.CONFLICT, ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, motivo), null);
	}

}
