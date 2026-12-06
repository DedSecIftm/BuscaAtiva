package io.github.dedseciftm.buscaativa.dto;

import java.time.Instant;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;

public record MensagemResponse(
		UUID id,
		String idDoAluno,
		String nomeDoAluno,
		String idTurma,
		Destinatario destinatario,
		UUID idRegra,
		String nomeDaRegra,
		String conteudo,
		StatusMensagem status,
		Instant criadoEm,
		Instant enviadoEm,
		String erroDeEnvio,
		int tentativasDeEnvio) {

	/** Quem recebe a mensagem; nulo nas mensagens registradas sem responsável. */
	public record Destinatario(String nome, String grauParentesco, String telefone) {
	}

	public static MensagemResponse de(Mensagem m) {
		var destinatario = m.getDestinatarioNome() == null ? null
				: new Destinatario(m.getDestinatarioNome(), m.getDestinatarioGrauParentesco(),
						m.getDestinatarioTelefone());
		return new MensagemResponse(m.getId(), m.getAluno().getIdDoAluno(), m.getAluno().getNome(),
				m.getAluno().getTurma().getIdTurma(), destinatario, m.getRegra().getId(), m.getRegra().getNome(),
				m.getConteudo(), m.getStatus(), m.getCriadoEm(), m.getEnviadoEm(), m.getErroDeEnvio(),
				m.getTentativasDeEnvio());
	}

}
