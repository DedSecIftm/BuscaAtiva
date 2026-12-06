package io.github.dedseciftm.buscaativa.comunicacao;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.NaoEnviada;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.Natureza;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Envia, uma a uma e fora da requisição, as mensagens que o usuário acabou de autorizar na tela de envio. Só as
 * mensagens informadas são enviadas: mensagens pendentes antigas nunca são tocadas por aqui. Há uma única fila, então
 * dois pedidos não enviam ao mesmo tempo, e há uma pausa entre as mensagens.
 */
@Component
public class EnvioEmSegundoPlano {

	private static final Logger log = LoggerFactory.getLogger(EnvioEmSegundoPlano.class);

	private final EnvioDeMensagemService envio;
	private final ComunicacaoProperties propriedades;
	private final ExecutorService fila = Executors.newSingleThreadExecutor(r -> {
		var thread = new Thread(r, "envio-de-mensagens");
		thread.setDaemon(true);
		return thread;
	});

	public EnvioEmSegundoPlano(EnvioDeMensagemService envio, ComunicacaoProperties propriedades) {
		this.envio = envio;
		this.propriedades = propriedades;
	}

	/** Coloca as mensagens na fila de envio e volta na hora. */
	public void enviar(List<UUID> ids) {
		if (ids.isEmpty()) {
			return;
		}
		var copia = List.copyOf(ids);
		fila.submit(() -> processar(copia));
	}

	private void processar(List<UUID> ids) {
		for (UUID id : ids) {
			try {
				var tentativa = envio.enviar(id);
				if (tentativa.resultado() instanceof NaoEnviada falha && falha.motivo().natureza() == Natureza.CONFIGURACAO) {
					// Sem provedor ou com chave recusada, insistir não adianta; as mensagens continuam pendentes.
					log.warn("Envio interrompido: {}", falha.detalhe());
					return;
				}
				Thread.sleep(propriedades.envio().pausaEntreEnviosMs());
			}
			catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				return;
			}
			catch (RuntimeException ex) {
				log.warn("Mensagem {} não pôde ser enviada: {}", id, ex.getMessage());
			}
		}
	}

	@PreDestroy
	void encerrar() {
		fila.shutdownNow();
	}

}
