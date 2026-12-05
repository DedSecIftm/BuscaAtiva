package io.github.dedseciftm.buscaativa.personalizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.FrequenciaImportada;
import io.github.dedseciftm.buscaativa.model.Importacao;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.Responsavel;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import org.junit.jupiter.api.Test;

class PersonalizadorDeMensagemTests {

	private final Aluno aluno = new Aluno("A1", new Turma("T-2026-1", 2026, NivelEscolar.MEDIO, "REG", Periodo.MANHA),
			"Maria da Silva");
	private final Responsavel responsavel = new Responsavel(aluno, "Ana Silva", "Mãe", "34999991234", null);
	private final RegraIrregularidade regra = new RegraIrregularidade("Faltas seguidas", TipoRegra.SEGUIDAS, 3, null);
	private final FrequenciaImportada frequencia = new FrequenciaImportada(
			new Importacao(Instant.now(), LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 13), "a.xlsx", "admin"), aluno,
			2, new BigDecimal("85.50"), 7, false);
	private final DadosDaMensagem dados = new DadosDaMensagem(aluno, responsavel, frequencia, regra);

	@Test
	void preencheTodasAsVariaveis() {
		var texto = "Olá {{nomeResponsavel}} ({{grauParentesco}}), {{primeiroNomeAluno}} / {{nomeAluno}} da {{turma}} "
				+ "teve {{faltas}} faltas e {{percentualPresenca}}% de presença entre {{periodoInicio}} e {{periodoFim}}. "
				+ "Regra: {{nomeRegra}} ({{faltasDaRegra}}).";

		assertThat(PersonalizadorDeMensagem.personalizar(texto, dados)).isEqualTo(
				"Olá Ana Silva (Mãe), Maria / Maria da Silva da T-2026-1 teve 7 faltas e 85,5% de presença entre "
						+ "02/03/2026 e 13/03/2026. Regra: Faltas seguidas (3).");
	}

	@Test
	void toleraEspacosERepeteVariaveis() {
		assertThat(PersonalizadorDeMensagem.personalizar("{{ faltas }} e {{faltas}}", dados)).isEqualTo("7 e 7");
	}

	@Test
	void textoSemVariaveisFicaIgual() {
		assertThat(PersonalizadorDeMensagem.personalizar("Sem nada $1 \\ {chaves}", dados))
			.isEqualTo("Sem nada $1 \\ {chaves}");
	}

	@Test
	void caracteresEspeciaisNoValorNaoQuebramASubstituicao() {
		var estranho = new Aluno("A2", aluno.getTurma(), "Zé $1 \\ Silva");

		assertThat(PersonalizadorDeMensagem.personalizar("{{nomeAluno}}",
				new DadosDaMensagem(estranho, null, null, regra))).isEqualTo("Zé $1 \\ Silva");
	}

	@Test
	void percentualInteiroNaoTemCasasDecimais() {
		var cem = new FrequenciaImportada(frequencia.getImportacao(), aluno, 3, new BigDecimal("100.00"), 0, false);

		assertThat(PersonalizadorDeMensagem.personalizar("{{percentualPresenca}}",
				new DadosDaMensagem(aluno, null, cem, regra))).isEqualTo("100");
	}

	@Test
	void identificaVariaveisDesconhecidasEUsadas() {
		var texto = "{{nomeAluno}} {{idade}} {{ faltas }} {{idade}} {{}}";

		assertThat(PersonalizadorDeMensagem.variaveisDesconhecidas(texto)).containsExactly("idade", "");
		assertThat(PersonalizadorDeMensagem.variaveisUsadas(texto))
			.containsExactly(VariavelDeMensagem.NOME_ALUNO, VariavelDeMensagem.FALTAS);
	}

}
