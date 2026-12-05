package io.github.dedseciftm.buscaativa.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Alunos irregulares de uma importação. Sem nenhuma importação, {@code importacao} é nulo e a lista, vazia. */
public record IrregularesResponse(ImportacaoConsultada importacao, List<IrregularResponse> alunos) {

	public record ImportacaoConsultada(UUID id, Instant dataHora, String nomeArquivo, LocalDate periodoInicio,
			LocalDate periodoFim) {
	}

}
