package io.github.dedseciftm.buscaativa.fila;

public enum StatusDaPendencia {

	/** Aluno sem responsável: aguardando o usuário cadastrar. */
	AGUARDANDO_RESPONSAVEL,

	/** Tem responsável; a mensagem espera na fila de envio. */
	NA_FILA_DE_ENVIO,

	ENVIADA,

	/** O envio falhou; permanece registrada para consulta. */
	FALHOU

}
