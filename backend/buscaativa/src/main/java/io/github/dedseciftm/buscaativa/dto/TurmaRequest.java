package io.github.dedseciftm.buscaativa.dto;

import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.Turma;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados para cadastrar uma turma. O id é o mesmo código que aparece na planilha, por exemplo 2079040. */
public record TurmaRequest(
		@NotBlank(message = "Informe o código da turma.")
		@Size(max = Turma.ID_MAX, message = "O código pode ter no máximo 12 caracteres.")
		String idTurma,

		@NotNull(message = "Informe o ano.")
		@Min(value = 1, message = "O ano deve estar entre 1 e 9.")
		@Max(value = 9, message = "O ano deve estar entre 1 e 9.")
		Integer ano,

		@NotNull(message = "Informe o nível escolar.")
		NivelEscolar nivelEscolar,

		@Size(max = Turma.TIPO_ENSINO_MAX, message = "O tipo de ensino pode ter no máximo 15 caracteres.")
		String tipoEnsino,

		Periodo periodo) {
}
