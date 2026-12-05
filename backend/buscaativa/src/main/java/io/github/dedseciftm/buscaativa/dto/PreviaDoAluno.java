package io.github.dedseciftm.buscaativa.dto;

/**
 * Prévia da mensagem de um aluno. Sem {@code conteudo}, o aluno não entra no envio e {@code motivo} explica por quê;
 * {@code semResponsavel} separa o caso que o usuário resolve cadastrando um responsável.
 */
public record PreviaDoAluno(String idDoAluno, String nome, String conteudo, boolean semResponsavel, String motivo) {
}
