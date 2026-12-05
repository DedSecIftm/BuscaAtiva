package io.github.dedseciftm.buscaativa.importacao;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Importacao;

/** Uma importação no histórico, só com os totais (sem as listas de erros e alunos). */
public record ResumoDaImportacao(UUID id, Instant dataHora, String nomeArquivo, String usuario,
		LocalDate periodoInicio, LocalDate periodoFim, int totalDeLinhas, int linhasValidas, int linhasComErro,
		int linhasDuplicadas, int alunosCriados, int alunosAtualizados) {

	public static ResumoDaImportacao de(Importacao i) {
		return new ResumoDaImportacao(i.getId(), i.getDataHora(), i.getNomeArquivo(), i.getUsuario(),
				i.getPeriodoInicio(), i.getPeriodoFim(), i.getTotalDeLinhas(), i.getLinhasValidas(),
				i.getLinhasComErro(), i.getLinhasDuplicadas(), i.getAlunosCriados(), i.getAlunosAtualizados());
	}

}
