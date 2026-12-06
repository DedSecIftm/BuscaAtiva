package io.github.dedseciftm.buscaativa.fila;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Consome a fila de envio em segundo plano, quando ligado com {@code fila.envio.processar=true}. Por padrão fica
 * desligado: o envio real é feito pela tela de preparar envio, e a pendência acompanha o resultado da mensagem
 * ({@link PendenciaService#aoEnviar} e {@link PendenciaService#aoFalhar}). Sem nenhuma etapa configurada, ligar isto
 * concluiria todo mundo sem enviar nada. Quando existir, passando cada aluno por todas as {@link EtapaDeProcessamento} na ordem.
 * O que acontece com o aluno é decidido pelas etapas; aqui só se cuida do fluxo da fila.
 *
 * <p>
 * Cada etapa concluída é gravada na hora, então uma nova tentativa depois de uma falha continua de onde parou. As etapas
 * rodam fora de transação (podem chamar serviços externos); só as leituras e gravações de estado têm transação, curta
 * e própria, de modo que uma falha em um aluno não afeta os demais.
 */
@Component
@ConditionalOnProperty(name = "fila.envio.processar", havingValue = "true")
public class ProcessadorDaFilaDeEnvio {

	private static final Logger log = LoggerFactory.getLogger(ProcessadorDaFilaDeEnvio.class);

	private final PendenciaRepository pendencias;
	private final ResponsavelRepository responsaveis;
	private final List<EtapaDeProcessamento> etapas;
	private final TransactionTemplate transacao;

	/** As etapas chegam ordenadas pelo {@code @Order} de cada uma. */
	public ProcessadorDaFilaDeEnvio(PendenciaRepository pendencias, ResponsavelRepository responsaveis,
			List<EtapaDeProcessamento> etapas, TransactionTemplate transacao) {
		var nomes = new HashSet<String>();
		for (var etapa : etapas) {
			if (etapa.nome() == null || etapa.nome().isBlank() || etapa.nome().contains(",")) {
				throw new IllegalStateException("Nome de etapa inválido (vazio ou com vírgula): " + etapa.getClass());
			}
			if (!nomes.add(etapa.nome())) {
				throw new IllegalStateException("Duas etapas de processamento com o nome \"" + etapa.nome() + "\"");
			}
		}
		this.pendencias = pendencias;
		this.responsaveis = responsaveis;
		this.etapas = etapas;
		this.transacao = transacao;
	}

	@Scheduled(fixedDelayString = "${fila.envio.intervalo-ms:10000}")
	public void processar() {
		for (UUID id : pendencias.idsComStatus(StatusDaPendencia.NA_FILA_DE_ENVIO)) {
			try {
				processar(id);
			}
			catch (RuntimeException ex) {
				log.error("Falha ao processar a pendência {}", id, ex);
				falhar(id, "Erro inesperado: " + ex.getMessage());
			}
		}
	}

	/** Estado lido do banco para uma pendência, antes de rodar as etapas. */
	private record Pronta(ContextoDoProcessamento contexto, Set<String> jaConcluidas) {
	}

	void processar(UUID id) {
		var pronta = transacao.execute(t -> preparar(id));
		if (pronta == null) {
			return;
		}
		for (var etapa : etapas) {
			if (pronta.jaConcluidas().contains(etapa.nome())) {
				continue;
			}
			try {
				etapa.executar(pronta.contexto());
			}
			catch (Exception ex) {
				log.warn("Etapa \"{}\" falhou para a pendência {}", etapa.nome(), id, ex);
				falhar(id, "Etapa \"" + etapa.nome() + "\": " + mensagem(ex));
				return;
			}
			transacao.executeWithoutResult(
					t -> pendencias.findById(id).ifPresent(p -> p.registrarEtapaConcluida(etapa.nome())));
		}
		// Se a pendência foi retirada ou mudou de fila enquanto as etapas rodavam, não mexe nela.
		transacao.executeWithoutResult(t -> pendencias.findById(id)
			.filter(p -> p.getStatus() == StatusDaPendencia.NA_FILA_DE_ENVIO)
			.ifPresent(Pendencia::concluir));
	}

	/** Devolve null se não há o que processar (a pendência saiu da fila ou o aluno ficou sem responsável). */
	private Pronta preparar(UUID id) {
		var pendencia = pendencias.carregar(id).orElse(null);
		if (pendencia == null || pendencia.getStatus() != StatusDaPendencia.NA_FILA_DE_ENVIO) {
			return null;
		}
		var aluno = pendencia.getAluno();
		var lista = responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc(aluno.getIdDoAluno());
		if (lista.isEmpty()) {
			// O último responsável foi excluído depois de entrar na fila: volta a esperar o cadastro.
			pendencia.mudarStatus(StatusDaPendencia.AGUARDANDO_RESPONSAVEL);
			return null;
		}
		return new Pronta(
				new ContextoDoProcessamento(aluno, List.copyOf(lista), pendencia.getFaltas(),
						pendencia.getPercentualPresenca()),
				pendencia.getEtapasConcluidas());
	}

	private void falhar(UUID id, String motivo) {
		transacao.executeWithoutResult(t -> pendencias.findById(id)
			.filter(p -> p.getStatus() == StatusDaPendencia.NA_FILA_DE_ENVIO)
			.ifPresent(p -> p.falhar(motivo)));
	}

	private static String mensagem(Exception ex) {
		return ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
	}

}
