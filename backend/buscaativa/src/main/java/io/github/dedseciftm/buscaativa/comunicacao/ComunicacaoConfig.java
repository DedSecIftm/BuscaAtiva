package io.github.dedseciftm.buscaativa.comunicacao;

import java.net.http.HttpClient;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/** Escolhe o provedor de comunicação a partir de {@code comunicacao.provedor}. É o único lugar que conhece todos eles. */
@Configuration
@EnableConfigurationProperties(ComunicacaoProperties.class)
public class ComunicacaoConfig {

	@Bean
	public ServicoComunicacao servicoDeComunicacao(ComunicacaoProperties propriedades) {
		var provedor = propriedades.provedor() == null ? "" : propriedades.provedor().trim().toLowerCase();
		return switch (provedor) {
			case "", "nenhum" -> new ServicoNaoConfigurado();
			case "simulado" -> new ServicoSimulado();
			case "evolution" -> evolution(propriedades.evolution());
			default -> throw new IllegalStateException("comunicacao.provedor \"" + propriedades.provedor()
					+ "\" desconhecido. Use nenhum, simulado ou evolution.");
		};
	}

	private static EvolutionApiServico evolution(ComunicacaoProperties.Evolution config) {
		if (!StringUtils.hasText(config.url()) || !StringUtils.hasText(config.apiKey())
				|| !StringUtils.hasText(config.instancia())) {
			throw new IllegalStateException(
					"Para usar a Evolution API, defina comunicacao.evolution.url, api-key e instancia.");
		}
		var cliente = HttpClient.newBuilder().connectTimeout(config.timeout()).build();
		var fabrica = new JdkClientHttpRequestFactory(cliente);
		fabrica.setReadTimeout(config.timeout());
		var http = RestClient.builder()
			.baseUrl(config.url().replaceAll("/+$", ""))
			.defaultHeader("apikey", config.apiKey())
			.requestFactory(fabrica)
			.build();
		return new EvolutionApiServico(http, config.instancia(), config.atrasoMs());
	}

}
