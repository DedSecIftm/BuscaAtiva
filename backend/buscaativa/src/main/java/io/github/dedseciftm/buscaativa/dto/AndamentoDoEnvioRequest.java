package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** Mensagens cujo andamento o usuário quer acompanhar, normalmente as que acabou de autorizar. */
public record AndamentoDoEnvioRequest(
		@NotEmpty(message = "Informe as mensagens.")
		@Size(max = 2000, message = "Acompanhe no máximo 2000 mensagens por vez.")
		List<UUID> ids) {
}
