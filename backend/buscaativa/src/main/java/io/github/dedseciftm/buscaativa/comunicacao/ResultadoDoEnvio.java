package io.github.dedseciftm.buscaativa.comunicacao;

/** Resultado de um envio: ou o provedor aceitou a mensagem, ou ela não saiu e há um motivo classificado. */
public sealed interface ResultadoDoEnvio {

	/** O provedor aceitou a mensagem. {@code idNoProvedor} serve para acompanhar a entrega depois. */
	record Enviada(String idNoProvedor) implements ResultadoDoEnvio {
	}

	/** A mensagem não saiu. {@code detalhe} é um texto curto para o usuário e para o suporte, sem dados sensíveis. */
	record NaoEnviada(MotivoDaFalha motivo, String detalhe) implements ResultadoDoEnvio {
	}

	/** O que o sistema deve fazer com a mensagem depois de cada tipo de falha. */
	enum Natureza {
		/** Repetir não adianta (por exemplo, o número não tem WhatsApp): a mensagem vai para FALHA. */
		DEFINITIVA,
		/** Pode dar certo mais tarde (provedor fora do ar, limite de envios): tenta de novo, até o máximo de tentativas. */
		TEMPORARIA,
		/** Problema de configuração, não da mensagem: ela continua pendente e a tentativa não é contada. */
		CONFIGURACAO
	}

	enum MotivoDaFalha {

		NAO_CONFIGURADO(Natureza.CONFIGURACAO),
		NAO_AUTORIZADO(Natureza.CONFIGURACAO),
		SEM_DESTINATARIO(Natureza.DEFINITIVA),
		NUMERO_INVALIDO(Natureza.DEFINITIVA),
		PROVEDOR_INDISPONIVEL(Natureza.TEMPORARIA),
		LIMITE_EXCEDIDO(Natureza.TEMPORARIA),
		ERRO_DESCONHECIDO(Natureza.TEMPORARIA);

		private final Natureza natureza;

		MotivoDaFalha(Natureza natureza) {
			this.natureza = natureza;
		}

		public Natureza natureza() {
			return natureza;
		}

	}

	static ResultadoDoEnvio enviada(String idNoProvedor) {
		return new Enviada(idNoProvedor);
	}

	static ResultadoDoEnvio falha(MotivoDaFalha motivo, String detalhe) {
		return new NaoEnviada(motivo, detalhe);
	}

}
