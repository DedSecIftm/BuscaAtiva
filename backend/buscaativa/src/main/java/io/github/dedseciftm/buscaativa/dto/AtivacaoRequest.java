package io.github.dedseciftm.buscaativa.dto;

import jakarta.validation.constraints.NotNull;

public record AtivacaoRequest(@NotNull(message = "Informe se a regra deve ficar ativa.") Boolean ativa) {
}
