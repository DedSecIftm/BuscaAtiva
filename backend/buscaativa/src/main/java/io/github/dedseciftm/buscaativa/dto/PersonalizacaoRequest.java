package io.github.dedseciftm.buscaativa.dto;

import jakarta.validation.constraints.NotBlank;

public record PersonalizacaoRequest(@NotBlank(message = "Informe o aluno.") String idDoAluno) {
}
