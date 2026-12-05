package io.github.dedseciftm.buscaativa.dto;

import java.time.Instant;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.ModeloMensagem;

public record ModeloMensagemResponse(
		UUID id,
		String titulo,
		String conteudo,
		UUID idRegra,
		String nomeDaRegra,
		boolean ativo,
		Instant criadoEm) {

	public static ModeloMensagemResponse de(ModeloMensagem m) {
		return new ModeloMensagemResponse(m.getId(), m.getTitulo(), m.getConteudo(), m.getRegra().getId(),
				m.getRegra().getNome(), m.isAtivo(), m.getCriadoEm());
	}

}
