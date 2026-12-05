package io.github.dedseciftm.buscaativa.dto;

import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import jakarta.validation.constraints.NotNull;

public record MensagemStatusRequest(@NotNull(message = "Informe o novo status.") StatusMensagem status) {
}
