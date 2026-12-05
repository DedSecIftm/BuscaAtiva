package io.github.dedseciftm.buscaativa.dto;

import java.util.List;

public record ConfirmacaoDeEnvioResponse(int criadas, List<Ignorado> ignorados) {

	/** Aluno que ficou de fora do envio e o motivo. */
	public record Ignorado(String idDoAluno, String motivo) {
	}

}
