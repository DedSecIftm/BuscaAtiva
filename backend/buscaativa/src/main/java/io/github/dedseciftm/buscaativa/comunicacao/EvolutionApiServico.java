package io.github.dedseciftm.buscaativa.comunicacao;

import java.util.LinkedHashMap;

import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.MotivoDaFalha;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Provedor de WhatsApp pela Evolution API v2 (https://docs.evolutionfoundation.com.br/). Autentica pelo cabeçalho
 * {@code apikey} (configurado no {@link RestClient}) e usa uma instância já criada e conectada ao WhatsApp da escola.
 *
 * <p>
 * Endpoints usados: {@code POST /message/sendText/{instancia}} e {@code GET /instance/connectionState/{instancia}}.
 * Conferido contra a Evolution API 2.3.7: o corpo do envio é {@code {"number", "text", "delay"}} (a página de referência
 * da documentação mostra {@code textMessage}, mas a API recusa esse formato com 400).
 */
public class EvolutionApiServico implements ServicoComunicacao {

	private static final Logger log = LoggerFactory.getLogger(EvolutionApiServico.class);
	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final RestClient http;
	private final String instancia;
	private final int atrasoMs;

	public EvolutionApiServico(RestClient http, String instancia, int atrasoMs) {
		this.http = http;
		this.instancia = instancia;
		this.atrasoMs = atrasoMs;
	}

	@Override
	public String nome() {
		return "evolution";
	}

	@Override
	public ResultadoDoEnvio enviar(MensagemParaEnvio mensagem) {
		var corpo = new LinkedHashMap<String, Object>();
		corpo.put("number", mensagem.telefone());
		corpo.put("text", mensagem.texto());
		// Simula a digitação antes de enviar, o que reduz o risco de o WhatsApp tratar o número como robô.
		corpo.put("delay", atrasoMs);
		try {
			return http.post()
				.uri("/message/sendText/{instancia}", instancia)
				.contentType(MediaType.APPLICATION_JSON)
				.body(corpo)
				.exchange((requisicao, resposta) -> interpretar(resposta.getStatusCode(), resposta.bodyTo(String.class),
						mensagem.referencia()));
		}
		catch (RestClientException ex) {
			// Rede fora do ar, tempo esgotado, conexão recusada: o provedor não respondeu.
			log.warn("Evolution API inacessível ao enviar {}: {}", mensagem.referencia(), ex.getMessage());
			return ResultadoDoEnvio.falha(MotivoDaFalha.PROVEDOR_INDISPONIVEL,
					"Não foi possível falar com a Evolution API.");
		}
	}

	/** Visível para teste: traduz a resposta HTTP da Evolution no resultado padronizado. */
	ResultadoDoEnvio interpretar(HttpStatusCode status, String corpo, String referencia) {
		var json = ler(corpo);
		if (status.is2xxSuccessful()) {
			var id = json == null ? null : json.path("key").path("id").asString(null);
			return ResultadoDoEnvio.enviada(id != null ? id : "sem-id");
		}
		var detalhe = mensagemDeErro(json);
		log.warn("Evolution API recusou {} com {}: {}", referencia, status.value(), detalhe);
		int codigo = status.value();
		if (codigo == 401 || codigo == 403) {
			return ResultadoDoEnvio.falha(MotivoDaFalha.NAO_AUTORIZADO,
					"A Evolution API recusou a chave (apikey). Confira a configuração.");
		}
		if (codigo == 404) {
			return ResultadoDoEnvio.falha(MotivoDaFalha.NAO_CONFIGURADO,
					"Instância \"" + instancia + "\" não encontrada na Evolution API.");
		}
		if (codigo == 429) {
			return ResultadoDoEnvio.falha(MotivoDaFalha.LIMITE_EXCEDIDO, "Limite de envios do provedor excedido.");
		}
		if (codigo == 400 && numeroSemWhatsapp(json)) {
			return ResultadoDoEnvio.falha(MotivoDaFalha.NUMERO_INVALIDO, "O número não tem WhatsApp.");
		}
		if (codigo >= 500) {
			// Com a instância desconectada, a Evolution responde 500; vale tentar de novo quando reconectar.
			return ResultadoDoEnvio.falha(MotivoDaFalha.PROVEDOR_INDISPONIVEL,
					"A Evolution API não conseguiu enviar (o WhatsApp está conectado?). " + detalhe);
		}
		return ResultadoDoEnvio.falha(MotivoDaFalha.ERRO_DESCONHECIDO,
				"Resposta inesperada da Evolution API (" + codigo + "). " + detalhe);
	}

	@Override
	public EstadoDaConexao verificarConexao() {
		try {
			return http.get()
				.uri("/instance/connectionState/{instancia}", instancia)
				.exchange((requisicao, resposta) -> {
					var status = resposta.getStatusCode().value();
					var json = ler(resposta.bodyTo(String.class));
					if (status == 401 || status == 403) {
						return EstadoDaConexao.indisponivel("A Evolution API recusou a chave (apikey).");
					}
					if (status == 404) {
						return EstadoDaConexao.indisponivel("Instância \"" + instancia + "\" não encontrada.");
					}
					if (status >= 400) {
						return EstadoDaConexao.indisponivel("Evolution API respondeu " + status + ".");
					}
					var estado = json == null ? "" : json.path("instance").path("state").asString("");
					return switch (estado) {
						case "open" -> EstadoDaConexao.conectado();
						case "connecting" -> EstadoDaConexao.desconectado("Conectando ao WhatsApp. Leia o QR code, se pedido.");
						case "close" -> EstadoDaConexao.desconectado("WhatsApp desconectado. Leia o QR code da instância.");
						default -> EstadoDaConexao.indisponivel("Estado desconhecido: " + estado);
					};
				});
		}
		catch (RestClientException ex) {
			return EstadoDaConexao.indisponivel("Não foi possível falar com a Evolution API.");
		}
	}

	private static JsonNode ler(String corpo) {
		if (corpo == null || corpo.isBlank()) {
			return null;
		}
		try {
			return JSON.readTree(corpo);
		}
		catch (RuntimeException ex) {
			return null;
		}
	}

	/** A Evolution responde {@code {"status":400,"response":{"message":[{"exists":false,"number":"..."}]}}}. */
	private static boolean numeroSemWhatsapp(JsonNode json) {
		if (json == null) {
			return false;
		}
		var mensagens = json.path("response").path("message");
		if (mensagens.isArray()) {
			for (var item : mensagens) {
				if (item.isObject() && item.path("exists").isBoolean() && !item.path("exists").asBoolean()) {
					return true;
				}
			}
		}
		return false;
	}

	private static String mensagemDeErro(JsonNode json) {
		if (json == null) {
			return "";
		}
		var mensagem = json.path("response").path("message");
		var texto = mensagem.isMissingNode() ? json.path("message").toString() : mensagem.toString();
		return texto.length() > 200 ? texto.substring(0, 200) : texto;
	}

}
