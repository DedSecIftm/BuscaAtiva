package io.github.dedseciftm.buscaativa.dto;

import jakarta.validation.constraints.NotNull;

public record AtivacaoModeloRequest(@NotNull(message = "Informe se o modelo deve ficar ativo.") Boolean ativo) {
}
