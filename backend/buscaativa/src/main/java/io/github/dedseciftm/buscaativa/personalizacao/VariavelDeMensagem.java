package io.github.dedseciftm.buscaativa.personalizacao;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;

/** Variáveis que podem ser usadas nos modelos de mensagem, escritas como {@code {{nomeAluno}}}. */
public enum VariavelDeMensagem {

	NOME_ALUNO("nomeAluno", "Nome completo do aluno", Fonte.ALUNO, d -> d.aluno().getNome()),
	PRIMEIRO_NOME_ALUNO("primeiroNomeAluno", "Primeiro nome do aluno", Fonte.ALUNO,
			d -> d.aluno().getNome().trim().split("\\s+")[0]),
	TURMA("turma", "Identificação da turma do aluno", Fonte.ALUNO, d -> d.aluno().getTurma().getIdTurma()),
	NOME_RESPONSAVEL("nomeResponsavel", "Nome do responsável", Fonte.RESPONSAVEL, d -> d.responsavel().getNome()),
	GRAU_PARENTESCO("grauParentesco", "Grau de parentesco do responsável (ex.: Mãe)", Fonte.RESPONSAVEL,
			d -> d.responsavel().getGrauParentesco()),
	FALTAS("faltas", "Número de faltas na última importação do aluno", Fonte.FREQUENCIA,
			d -> String.valueOf(d.frequencia().getFaltas())),
	PERCENTUAL_PRESENCA("percentualPresenca", "Percentual de presença (ex.: 85,5)", Fonte.FREQUENCIA,
			d -> percentual(d.frequencia().getPercentualPresenca())),
	PERIODO_INICIO("periodoInicio", "Início do período da frequência (dd/MM/aaaa)", Fonte.FREQUENCIA,
			d -> data(d.frequencia().getImportacao().getPeriodoInicio())),
	PERIODO_FIM("periodoFim", "Fim do período da frequência (dd/MM/aaaa)", Fonte.FREQUENCIA,
			d -> data(d.frequencia().getImportacao().getPeriodoFim())),
	NOME_REGRA("nomeRegra", "Nome da regra de irregularidade", Fonte.REGRA, d -> d.regra().getNome()),
	FALTAS_DA_REGRA("faltasDaRegra", "Quantidade de faltas que caracteriza a irregularidade", Fonte.REGRA,
			d -> String.valueOf(d.regra().getQuantidadeFaltas()));

	/** De onde vem o dado; define o que precisa existir para a variável ser preenchida. */
	public enum Fonte {
		ALUNO("o aluno"), RESPONSAVEL("um responsável cadastrado para o aluno"),
		FREQUENCIA("uma frequência importada do aluno"), REGRA("a regra");

		private final String descricao;

		Fonte(String descricao) {
			this.descricao = descricao;
		}

		public String descricao() {
			return descricao;
		}
	}

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final String nome;
	private final String descricao;
	private final Fonte fonte;
	private final Function<DadosDaMensagem, String> valor;

	VariavelDeMensagem(String nome, String descricao, Fonte fonte, Function<DadosDaMensagem, String> valor) {
		this.nome = nome;
		this.descricao = descricao;
		this.fonte = fonte;
		this.valor = valor;
	}

	public String nome() {
		return nome;
	}

	public String descricao() {
		return descricao;
	}

	public Fonte fonte() {
		return fonte;
	}

	String valorEm(DadosDaMensagem dados) {
		return valor.apply(dados);
	}

	public static Optional<VariavelDeMensagem> porNome(String nome) {
		return Arrays.stream(values()).filter(v -> v.nome.equals(nome)).findFirst();
	}

	private static String data(java.time.LocalDate data) {
		return DATA.format(data);
	}

	private static String percentual(BigDecimal valor) {
		return valor.stripTrailingZeros().toPlainString().replace('.', ',');
	}

}
