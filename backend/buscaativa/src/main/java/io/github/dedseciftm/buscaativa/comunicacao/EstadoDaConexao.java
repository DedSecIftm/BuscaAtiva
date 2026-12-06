package io.github.dedseciftm.buscaativa.comunicacao;

/** Situação do provedor naquele momento. */
public record EstadoDaConexao(Situacao situacao, String detalhe) {

	public enum Situacao {
		/** Pronto para enviar. */
		CONECTADO,
		/** O provedor responde, mas não consegue enviar (por exemplo, WhatsApp desconectado: falta ler o QR code). */
		DESCONECTADO,
		/** Não foi possível falar com o provedor, ou nenhum está configurado. */
		INDISPONIVEL
	}

	public static EstadoDaConexao conectado() {
		return new EstadoDaConexao(Situacao.CONECTADO, null);
	}

	public static EstadoDaConexao desconectado(String detalhe) {
		return new EstadoDaConexao(Situacao.DESCONECTADO, detalhe);
	}

	public static EstadoDaConexao indisponivel(String detalhe) {
		return new EstadoDaConexao(Situacao.INDISPONIVEL, detalhe);
	}

}
