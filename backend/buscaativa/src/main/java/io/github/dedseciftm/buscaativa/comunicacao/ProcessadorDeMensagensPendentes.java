package io.github.dedseciftm.buscaativa.comunicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.NaoEnviada;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.Natureza;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Envia, em segundo plano, as mensagens que o usuário autorizou (PENDENTE). Pega um lote por vez, com uma pequena pausa
 * entre os envios, e para o lote ao primeiro problema de configuração (não adianta insistir sem credencial). Pode ser
 * desligado com {@code comunicacao.envio.automatico=false}; as mensagens continuam podendo ser enviadas uma a uma pela
 * tela.
 */
@Component
@ConditionalOnProperty(name = "comunicacao.envio.automatico", havingValue = "true", matchIfMissing = false)
public class ProcessadorDeMensagensPendentes {

	private static final Logger log = LoggerFactory.getLogger(ProcessadorDeMensagensPendentes.class);

	private final MensagemRepository mensagens;
	private final EnvioDeMensagemService envio;
	private final ServicoComunicacao comunicacao;
	private final ComunicacaoProperties propriedades;
	private final Clock relogio;

	public ProcessadorDeMensagensPendentes(MensagemRepository mensagens, EnvioDeMensagemService envio,
			ServicoComunicacao comunicacao, ComunicacaoProperties propriedades, Clock relogio) {
		this.mensagens = mensagens;
		this.envio = envio;
		this.comunicacao = comunicacao;
		this.propriedades = propriedades;
		this.relogio = relogio;
	}

	@Scheduled(fixedDelayString = "${comunicacao.envio.intervalo-ms:10000}")
	public void processar() {
		if (comunicacao instanceof ServicoNaoConfigurado) {
			return;
		}
		var config = propriedades.envio();
		var limite = Instant.now(relogio).minus(config.esperaEntreTentativas());
		for (UUID id : mensagens.idsParaEnviar(limite, PageRequest.of(0, config.tamanhoDoLote()))) {
			try {
				var tentativa = envio.enviar(id);
				if (tentativa.resultado() instanceof NaoEnviada falha && falha.motivo().natureza() == Natureza.CONFIGURACAO) {
					log.warn("Envio automático interrompido: {}", falha.detalhe());
					return;
				}
				Thread.sleep(config.pausaEntreEnviosMs());
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				return;
			}
			catch (RuntimeException ex) {
				// Mensagem cancelada ou removida durante o lote, por exemplo: segue para a próxima.
				log.warn("Mensagem {} não pôde ser enviada agora: {}", id, ex.getMessage());
			}
		}
	}

}
