package io.github.dedseciftm.buscaativa.comunicacao;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuração externa da comunicação (prefixo {@code comunicacao}). Credenciais e endereços vêm de variáveis de
 * ambiente, nunca do código. Ver {@code application.properties} e {@code .env.example}.
 *
 * @param provedor {@code nenhum} (padrão: nada é enviado), {@code simulado} (só registra no log, para testar o fluxo) ou
 *        {@code evolution}
 */
@ConfigurationProperties("comunicacao")
public record ComunicacaoProperties(@DefaultValue("nenhum") String provedor, @DefaultValue Evolution evolution,
		@DefaultValue Envio envio) {

	/** Parâmetros da Evolution API (WhatsApp). */
	public record Evolution(String url, String apiKey, String instancia, @DefaultValue("15s") Duration timeout,
			@DefaultValue("1200") int atrasoMs) {
	}

	/** Parâmetros do processamento das mensagens pendentes. */
	public record Envio(@DefaultValue("10000") long intervaloMs, @DefaultValue("20") int tamanhoDoLote,
			@DefaultValue("1500") long pausaEntreEnviosMs, @DefaultValue("3") int maximoDeTentativas,
			@DefaultValue("5m") Duration esperaEntreTentativas) {
	}

}
