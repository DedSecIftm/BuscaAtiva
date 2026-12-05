package io.github.dedseciftm.buscaativa.model;

/** Por que uma linha da planilha não entrou na importação. */
public enum TipoDeErro {

	/** Dados inválidos: a linha foi recusada. */
	INVALIDA,

	/** O mesmo aluno aparece de novo mais abaixo: esta linha foi descartada e vale a última ocorrência. */
	DUPLICADA

}
