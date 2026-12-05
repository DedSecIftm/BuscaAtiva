package io.github.dedseciftm.buscaativa.importacao;

/** Aluno citado no relatório da importação (novo no sistema ou sem responsável). */
public record AlunoDoRelatorio(String idDoAluno, String nome, String idTurma) {
}
