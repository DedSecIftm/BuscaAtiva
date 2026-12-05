package io.github.dedseciftm.buscaativa.fila;

import java.math.BigDecimal;

import io.github.dedseciftm.buscaativa.model.Aluno;

/** Uma linha da planilha, já ligada ao aluno persistido. */
public record DadosDaPendencia(Aluno aluno, int faltas, BigDecimal percentualPresenca) {
}
