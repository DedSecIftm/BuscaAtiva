package io.github.dedseciftm.buscaativa.comunicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;

import org.junit.jupiter.api.Test;

class ComunicacaoConfigTests {

	private static ComunicacaoProperties props(String provedor, String url, String chave, String instancia) {
		return new ComunicacaoProperties(provedor, new ComunicacaoProperties.Evolution(url, chave, instancia,
				Duration.ofSeconds(5), 0), new ComunicacaoProperties.Envio(10000, 20, 0, 3, Duration.ofMinutes(5)));
	}

	private final ComunicacaoConfig config = new ComunicacaoConfig();

	@Test
	void semProvedorNadaEEnviado() {
		var servico = config.servicoDeComunicacao(props("nenhum", "", "", ""));
		assertThat(servico).isInstanceOf(ServicoNaoConfigurado.class);
		var resultado = servico.enviar(new MensagemParaEnvio("5534999991234", "oi", "r"));
		assertThat(resultado).isInstanceOf(ResultadoDoEnvio.NaoEnviada.class);
	}

	@Test
	void escolheOProvedorSimulado() {
		var servico = config.servicoDeComunicacao(props("Simulado", "", "", ""));
		assertThat(servico.nome()).isEqualTo("simulado");
		assertThat(servico.enviar(new MensagemParaEnvio("5534999991234", "oi", "r"))).isInstanceOf(ResultadoDoEnvio.Enviada.class);
	}

	@Test
	void escolheAEvolutionQuandoConfigurada() {
		var servico = config.servicoDeComunicacao(props("evolution", "http://localhost:8080/", "k", "escola"));
		assertThat(servico).isInstanceOf(EvolutionApiServico.class);
	}

	@Test
	void evolutionSemCredenciaisFalhaNaPartida() {
		assertThatThrownBy(() -> config.servicoDeComunicacao(props("evolution", "http://x", "", "escola")))
			.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void provedorDesconhecidoFalhaNaPartida() {
		assertThatThrownBy(() -> config.servicoDeComunicacao(props("zap", "", "", "")))
			.isInstanceOf(IllegalStateException.class)
			.hasMessageContaining("zap");
	}

}
