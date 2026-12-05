package io.github.dedseciftm.buscaativa.fila;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Etapa provisória: só registra no log o que seria feito. Serve de exemplo. Quando houver etapas reais (WhatsApp,
 * e-mail...), apague esta classe.
 */
@Component
@Order(1000)
public class EtapaEmLog implements EtapaDeProcessamento {

	private static final Logger log = LoggerFactory.getLogger(EtapaEmLog.class);

	@Override
	public String nome() {
		return "log";
	}

	@Override
	public void executar(ContextoDoProcessamento contexto) {
		var contatos = contexto.responsaveis()
			.stream()
			.map(r -> r.getNome() + " (" + r.getTelefone() + ")")
			.collect(Collectors.joining(", "));
		log.info("Processando {}: {} faltas, {}% de presença. Responsáveis: {}", contexto.aluno().getNome(),
				contexto.faltas(), contexto.percentualPresenca(), contatos);
	}

}
