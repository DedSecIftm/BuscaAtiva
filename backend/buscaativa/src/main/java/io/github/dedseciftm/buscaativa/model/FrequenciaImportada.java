package io.github.dedseciftm.buscaativa.model;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Frequência de um aluno em uma importação: a presença e as faltas no período informado. */
@Entity
@Table(name = "frequencia_importada",
		uniqueConstraints = @UniqueConstraint(columnNames = { "id_importacao", "id_aluno" }),
		indexes = @Index(columnList = "id_aluno"))
public class FrequenciaImportada {

	// O id é gerado na aplicação (UUID), o que mantém as inserções em lote; com IDENTITY o Hibernate grava uma a uma.
	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_importacao", nullable = false)
	private Importacao importacao;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_aluno", nullable = false)
	private Aluno aluno;

	/** Linha da planilha de onde veio, para rastrear a origem do dado. */
	@Column(nullable = false)
	private int numeroDaLinha;

	@Column(nullable = false, precision = 5, scale = 2)
	private BigDecimal percentualPresenca;

	@Column(nullable = false)
	private int faltas;

	/** Se o aluno ainda não existia no sistema e foi criado por esta importação. */
	@Column(nullable = false)
	private boolean alunoNovo;

	protected FrequenciaImportada() {
	}

	public FrequenciaImportada(Importacao importacao, Aluno aluno, int numeroDaLinha, BigDecimal percentualPresenca,
			int faltas, boolean alunoNovo) {
		this.importacao = importacao;
		this.aluno = aluno;
		this.numeroDaLinha = numeroDaLinha;
		this.percentualPresenca = percentualPresenca;
		this.faltas = faltas;
		this.alunoNovo = alunoNovo;
	}

	public UUID getId() {
		return id;
	}

	public Importacao getImportacao() {
		return importacao;
	}

	public Aluno getAluno() {
		return aluno;
	}

	public int getNumeroDaLinha() {
		return numeroDaLinha;
	}

	public BigDecimal getPercentualPresenca() {
		return percentualPresenca;
	}

	public int getFaltas() {
		return faltas;
	}

	public boolean isAlunoNovo() {
		return alunoNovo;
	}

}
