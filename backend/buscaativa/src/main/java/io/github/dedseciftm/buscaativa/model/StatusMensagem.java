package io.github.dedseciftm.buscaativa.model;

import java.util.EnumSet;
import java.util.Set;

/** Situação da mensagem no envio. ENTREGUE, FALHA e CANCELADA são finais. */
public enum StatusMensagem {

	PENDENTE, ENVIADA, ENTREGUE, FALHA, CANCELADA;

	public Set<StatusMensagem> proximos() {
		return switch (this) {
			case PENDENTE -> EnumSet.of(ENVIADA, FALHA, CANCELADA);
			case ENVIADA -> EnumSet.of(ENTREGUE, FALHA);
			case ENTREGUE, FALHA, CANCELADA -> EnumSet.noneOf(StatusMensagem.class);
		};
	}

	public boolean podeIrPara(StatusMensagem novo) {
		return proximos().contains(novo);
	}

}
