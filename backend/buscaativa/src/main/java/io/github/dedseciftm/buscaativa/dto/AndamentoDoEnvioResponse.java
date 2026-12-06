package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.StatusMensagem;

/**
 * Situação de um conjunto de mensagens: quantas há em cada status e quais tiveram problema. {@code concluido} fica
 * verdadeiro quando não resta nenhuma pendente; {@code idsPendentes} permite tentar enviar de novo as que ficaram na fila.
 */
public record AndamentoDoEnvioResponse(int total, int pendentes, int enviadas, int entregues, int falhas, int canceladas,
		boolean concluido, List<ComProblema> comProblema, List<UUID> idsPendentes) {

	/** Mensagem que falhou, ou que continua pendente com um erro (por exemplo, WhatsApp desconectado). */
	public record ComProblema(UUID id, String idDoAluno, String nomeDoAluno, StatusMensagem status, String erro,
			int tentativas) {
	}
}
