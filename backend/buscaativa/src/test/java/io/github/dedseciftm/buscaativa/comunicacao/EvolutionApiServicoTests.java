package io.github.dedseciftm.buscaativa.comunicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import io.github.dedseciftm.buscaativa.comunicacao.EstadoDaConexao.Situacao;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.Enviada;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.MotivoDaFalha;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.NaoEnviada;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class EvolutionApiServicoTests {

	private static final String BASE = "http://evolution.test";

	private MockRestServiceServer servidor;
	private EvolutionApiServico servico;

	@BeforeEach
	void prepara() {
		var builder = RestClient.builder().baseUrl(BASE).defaultHeader("apikey", "segredo");
		servidor = MockRestServiceServer.bindTo(builder).build();
		servico = new EvolutionApiServico(builder.build(), "escola", 1200);
	}

	private ResultadoDoEnvio enviar() {
		return servico.enviar(new MensagemParaEnvio("5534999991234", "Olá", "ref-1"));
	}

	private void responde(HttpStatus status, String corpo) {
		servidor.expect(requestTo(BASE + "/message/sendText/escola"))
			.andExpect(method(HttpMethod.POST))
			.andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(corpo));
	}

	@Test
	void enviaNoFormatoDaEvolutionComAChave() {
		servidor.expect(requestTo(BASE + "/message/sendText/escola"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("apikey", "segredo"))
			.andExpect(jsonPath("$.number").value("5534999991234"))
			.andExpect(jsonPath("$.text").value("Olá"))
			.andExpect(jsonPath("$.delay").value(1200))
			.andRespond(withSuccess("{\"key\":{\"id\":\"ABC123\"},\"status\":\"PENDING\"}", MediaType.APPLICATION_JSON));

		var resultado = enviar();

		assertThat(resultado).isInstanceOf(Enviada.class);
		assertThat(((Enviada) resultado).idNoProvedor()).isEqualTo("ABC123");
		servidor.verify();
	}

	@Test
	void sucessoSemIdUsaUmMarcador() {
		responde(HttpStatus.CREATED, "{}");
		assertThat(((Enviada) enviar()).idNoProvedor()).isEqualTo("sem-id");
	}

	@Test
	void chaveRecusadaEProblemaDeConfiguracao() {
		responde(HttpStatus.UNAUTHORIZED, "{\"status\":401,\"error\":\"Unauthorized\",\"response\":{\"message\":\"Unauthorized\"}}");
		assertThat(motivo(enviar())).isEqualTo(MotivoDaFalha.NAO_AUTORIZADO);
	}

	@Test
	void instanciaInexistenteEProblemaDeConfiguracao() {
		responde(HttpStatus.NOT_FOUND, "{\"status\":404,\"error\":\"Not Found\",\"response\":{\"message\":[\"The \\\"escola\\\" instance does not exist\"]}}");
		assertThat(motivo(enviar())).isEqualTo(MotivoDaFalha.NAO_CONFIGURADO);
	}

	@Test
	void numeroSemWhatsappEFalhaDefinitiva() {
		responde(HttpStatus.BAD_REQUEST,
				"{\"status\":400,\"error\":\"Bad Request\",\"response\":{\"message\":[{\"jid\":\"5534999991234@s.whatsapp.net\",\"exists\":false,\"number\":\"5534999991234\"}]}}");
		var resultado = enviar();
		assertThat(motivo(resultado)).isEqualTo(MotivoDaFalha.NUMERO_INVALIDO);
		assertThat(((NaoEnviada) resultado).motivo().natureza()).isEqualTo(ResultadoDoEnvio.Natureza.DEFINITIVA);
	}

	@Test
	void erroDoServidorEFalhaTemporaria() {
		responde(HttpStatus.INTERNAL_SERVER_ERROR, "{\"status\":500,\"error\":\"Internal Server Error\",\"response\":{\"message\":\"Connection Closed\"}}");
		var resultado = enviar();
		assertThat(motivo(resultado)).isEqualTo(MotivoDaFalha.PROVEDOR_INDISPONIVEL);
		assertThat(((NaoEnviada) resultado).motivo().natureza()).isEqualTo(ResultadoDoEnvio.Natureza.TEMPORARIA);
	}

	@Test
	void limiteExcedidoEFalhaTemporaria() {
		responde(HttpStatus.TOO_MANY_REQUESTS, "");
		assertThat(motivo(enviar())).isEqualTo(MotivoDaFalha.LIMITE_EXCEDIDO);
	}

	@Test
	void redeForaDoArEFalhaTemporariaSemEstourarExcecao() {
		servidor.expect(requestTo(BASE + "/message/sendText/escola"))
			.andRespond(request -> {
				throw new IOException("conexão recusada");
			});
		assertThat(motivo(enviar())).isEqualTo(MotivoDaFalha.PROVEDOR_INDISPONIVEL);
	}

	@Test
	void respostaInesperadaEFalhaTemporaria() {
		responde(HttpStatus.CONFLICT, "não é json");
		assertThat(motivo(enviar())).isEqualTo(MotivoDaFalha.ERRO_DESCONHECIDO);
	}

	@Test
	void conexaoAbertaEstaConectada() {
		estado("{\"instance\":{\"instanceName\":\"escola\",\"state\":\"open\"}}");
		assertThat(servico.verificarConexao().situacao()).isEqualTo(Situacao.CONECTADO);
	}

	@Test
	void conexaoFechadaEstaDesconectada() {
		estado("{\"instance\":{\"instanceName\":\"escola\",\"state\":\"close\"}}");
		assertThat(servico.verificarConexao().situacao()).isEqualTo(Situacao.DESCONECTADO);
	}

	@Test
	void instanciaInexistenteNaVerificacaoEIndisponivel() {
		servidor.expect(requestTo(BASE + "/instance/connectionState/escola"))
			.andRespond(withStatus(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON).body("{}"));
		assertThat(servico.verificarConexao().situacao()).isEqualTo(Situacao.INDISPONIVEL);
	}

	private void estado(String corpo) {
		servidor.expect(requestTo(BASE + "/instance/connectionState/escola"))
			.andExpect(header("apikey", "segredo"))
			.andRespond(withSuccess(corpo, MediaType.APPLICATION_JSON));
	}

	private static MotivoDaFalha motivo(ResultadoDoEnvio resultado) {
		return ((NaoEnviada) resultado).motivo();
	}

}
