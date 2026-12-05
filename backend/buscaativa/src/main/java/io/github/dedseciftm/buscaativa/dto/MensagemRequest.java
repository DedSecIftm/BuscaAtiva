package io.github.dedseciftm.buscaativa.dto;

import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MensagemRequest(
		@NotBlank(message = "Informe o aluno.")
		String idDoAluno,

		@NotNull(message = "Informe a regra de irregularidade.")
		UUID idRegra,

		@NotBlank(message = "Escreva o conteúdo da mensagem.")
		@Size(max = Mensagem.CONTEUDO_MAX, message = "A mensagem pode ter no máximo 1000 caracteres.")
		String conteudo) {
}
