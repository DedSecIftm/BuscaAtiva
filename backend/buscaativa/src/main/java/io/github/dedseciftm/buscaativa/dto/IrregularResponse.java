package io.github.dedseciftm.buscaativa.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Aluno que se enquadra em ao menos uma regra de irregularidade ativa na importação consultada. */
public record IrregularResponse(
		String idDoAluno,
		String nome,
		String idTurma,
		int faltas,
		BigDecimal percentualPresenca,
		List<RegraDoAluno> regras,
		long quantidadeResponsaveis) {

	public record RegraDoAluno(UUID id, String nome) {
	}

}
