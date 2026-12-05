package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record PreviaEmLoteRequest(
		@NotNull(message = "Escolha o modelo de mensagem.")
		UUID idModelo,

		@NotEmpty(message = "Selecione ao menos um aluno.")
		List<String> idsDosAlunos) {
}
