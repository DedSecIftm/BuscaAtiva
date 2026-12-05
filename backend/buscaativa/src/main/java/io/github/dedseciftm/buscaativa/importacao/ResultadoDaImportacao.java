package io.github.dedseciftm.buscaativa.importacao;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Relatório completo de uma importação, devolvido ao importar e ao consultar o histórico.
 *
 * <p>
 * {@code totalDeLinhas} = {@code linhasValidas} + {@code linhasComErro} + {@code linhasDuplicadas}. Os erros vêm
 * ordenados pela linha da planilha. {@code semResponsavel} reflete a situação atual dos cadastros, então diminui à
 * medida que os responsáveis são cadastrados.
 */
public record ResultadoDaImportacao(UUID id, Instant dataHora, String nomeArquivo, String usuario,
		LocalDate periodoInicio, LocalDate periodoFim, int totalDeLinhas, int linhasValidas, int linhasComErro,
		int linhasDuplicadas, int turmasCriadas, int alunosCriados, int alunosAtualizados, int alunosSemResponsavel,
		List<ErroDeLinha> erros, List<AlunoDoRelatorio> alunosNovos, List<AlunoDoRelatorio> semResponsavel) {
}
