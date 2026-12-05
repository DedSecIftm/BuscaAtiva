package io.github.dedseciftm.buscaativa.dto;

import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.personalizacao.PersonalizadorDeMensagem;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados para criar ou editar um modelo. {@code ativo} é opcional: na criação vale true e na edição mantém o atual. */
public record ModeloMensagemRequest(
		@NotBlank(message = "Dê um título para o modelo.")
		@Size(max = ModeloMensagem.TITULO_MAX, message = "O título pode ter no máximo 100 caracteres.")
		String titulo,

		@NotBlank(message = "Escreva o conteúdo do modelo.")
		@Size(max = ModeloMensagem.CONTEUDO_MAX, message = "O conteúdo pode ter no máximo 1000 caracteres.")
		String conteudo,

		@NotNull(message = "Escolha a regra de irregularidade do modelo.")
		UUID idRegra,

		Boolean ativo) {

	@AssertTrue(message = "O conteúdo usa variáveis desconhecidas, como {{nome}}. Consulte a lista em /api/modelos-mensagem/variaveis.")
	public boolean isVariaveisValidas() {
		return conteudo == null || PersonalizadorDeMensagem.variaveisDesconhecidas(conteudo).isEmpty();
	}

}
