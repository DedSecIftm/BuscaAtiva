package io.github.dedseciftm.buscaativa.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

public class TurmaComAlunosException extends ErrorResponseException {

	public TurmaComAlunosException(String id, long quantidade) {
		super(HttpStatus.CONFLICT, ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "A turma " + id + " tem "
				+ quantidade + (quantidade == 1 ? " aluno" : " alunos") + " e não pode ser excluída."), null);
	}

}
