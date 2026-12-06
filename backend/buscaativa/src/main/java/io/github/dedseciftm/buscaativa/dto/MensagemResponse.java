package io.github.dedseciftm.buscaativa.dto;

import java.time.Instant;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;

public record MensagemResponse(
		UUID id,
		String idDoAluno,
		String nomeDoAluno,
		UUID idRegra,
		String nomeDaRegra,
		String conteudo,
		StatusMensagem status,
		Instant criadoEm,
		Instant enviadoEm,
		String erroDeEnvio,
		int tentativasDeEnvio) {

	public static MensagemResponse de(Mensagem m) {
		return new MensagemResponse(m.getId(), m.getAluno().getIdDoAluno(), m.getAluno().getNome(), m.getRegra().getId(),
				m.getRegra().getNome(), m.getConteudo(), m.getStatus(), m.getCriadoEm(), m.getEnviadoEm(), m.getErroDeEnvio(),
				m.getTentativasDeEnvio());
	}

}
