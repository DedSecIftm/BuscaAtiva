package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mensagens revisadas pelo usuário, uma por aluno, que ele autorizou enviar. */
public record ConfirmacaoDeEnvioRequest(
		@NotNull(message = "Escolha o modelo de mensagem.")
		UUID idModelo,

		@NotEmpty(message = "Selecione ao menos um aluno.")
		List<@Valid ItemDeEnvio> itens) {

	public record ItemDeEnvio(
			@NotBlank(message = "Informe o aluno.")
			String idDoAluno,

			@NotBlank(message = "A mensagem não pode ficar vazia.")
			@Size(max = Mensagem.CONTEUDO_MAX, message = "A mensagem pode ter no máximo 1000 caracteres.")
			String conteudo) {
	}

}
