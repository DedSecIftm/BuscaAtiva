package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.UUID;

public record ConfirmacaoDeEnvioResponse(int criadas, List<UUID> idsDasMensagens, List<Ignorado> ignorados) {

	/** Aluno que ficou de fora do envio e o motivo. */
	public record Ignorado(String idDoAluno, String motivo) {
	}

}
