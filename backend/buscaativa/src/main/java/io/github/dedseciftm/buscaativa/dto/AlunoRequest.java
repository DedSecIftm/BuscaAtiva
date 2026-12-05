package io.github.dedseciftm.buscaativa.dto;

import io.github.dedseciftm.buscaativa.model.Aluno;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados para cadastrar um aluno. A matrícula (ID SIMADE) é a mesma que vem na planilha. */
public record AlunoRequest(
		@NotBlank(message = "Informe a matrícula do aluno.")
		@Size(max = Aluno.ID_MAX, message = "A matrícula pode ter no máximo 16 caracteres.")
		String idDoAluno,

		@NotBlank(message = "Informe o nome do aluno.")
		@Size(max = Aluno.NOME_MAX, message = "O nome pode ter no máximo 100 caracteres.")
		String nome,

		@NotBlank(message = "Informe a turma.")
		String idTurma) {
}
