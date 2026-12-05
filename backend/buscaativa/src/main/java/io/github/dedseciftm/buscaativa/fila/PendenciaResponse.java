package io.github.dedseciftm.buscaativa.fila;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PendenciaResponse(UUID id, String idDoAluno, String nomeDoAluno, String idTurma, int faltas,
		BigDecimal percentualPresenca, StatusDaPendencia status, String erro, List<String> etapasConcluidas,
		Instant criadoEm, Instant atualizadoEm) {

	public static PendenciaResponse de(Pendencia p) {
		var aluno = p.getAluno();
		return new PendenciaResponse(p.getId(), aluno.getIdDoAluno(), aluno.getNome(), aluno.getTurma().getIdTurma(),
				p.getFaltas(), p.getPercentualPresenca(), p.getStatus(), p.getErro(),
				List.copyOf(p.getEtapasConcluidas()), p.getCriadoEm(), p.getAtualizadoEm());
	}

}
