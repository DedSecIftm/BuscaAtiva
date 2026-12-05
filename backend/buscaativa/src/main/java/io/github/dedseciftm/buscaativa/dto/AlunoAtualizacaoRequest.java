package io.github.dedseciftm.buscaativa.dto;

import io.github.dedseciftm.buscaativa.model.Aluno;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados que podem ser editados em um aluno; a matrícula não muda. */
public record AlunoAtualizacaoRequest(
		@NotBlank(message = "Informe o nome do aluno.")
		@Size(max = Aluno.NOME_MAX, message = "O nome pode ter no máximo 100 caracteres.")
		String nome,

		@NotBlank(message = "Informe a turma.")
		String idTurma) {
}
