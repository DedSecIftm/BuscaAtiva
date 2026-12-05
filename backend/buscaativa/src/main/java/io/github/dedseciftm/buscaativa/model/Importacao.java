package io.github.dedseciftm.buscaativa.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Registro de uma importação de planilha: quando foi feita, por quem, a que período a frequência se refere e os totais
 * do resultado. As frequências e os erros de cada linha ficam em {@link FrequenciaImportada} e
 * {@link ErroDaImportacao}.
 */
@Entity
@Table(name = "importacao")
public class Importacao {

	public static final int NOME_ARQUIVO_MAX = 255;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@Column(nullable = false)
	private Instant dataHora;

	@Column(nullable = false)
	private LocalDate periodoInicio;

	@Column(nullable = false)
	private LocalDate periodoFim;

	@Column(nullable = false, length = NOME_ARQUIVO_MAX)
	private String nomeArquivo;

	/** E-mail de quem importou. */
	@Column(length = 255)
	private String usuario;

	private int totalDeLinhas;

	private int linhasValidas;

	private int linhasComErro;

	private int linhasDuplicadas;

	private int turmasCriadas;

	private int alunosCriados;

	private int alunosAtualizados;

	private int alunosSemResponsavel;

	protected Importacao() {
	}

	public Importacao(Instant dataHora, LocalDate periodoInicio, LocalDate periodoFim, String nomeArquivo,
			String usuario) {
		this.dataHora = dataHora;
		this.periodoInicio = periodoInicio;
		this.periodoFim = periodoFim;
		this.nomeArquivo = nomeArquivo;
		this.usuario = usuario;
	}

	public void registrarTotais(int totalDeLinhas, int linhasValidas, int linhasComErro, int linhasDuplicadas,
			int turmasCriadas, int alunosCriados, int alunosAtualizados, int alunosSemResponsavel) {
		this.totalDeLinhas = totalDeLinhas;
		this.linhasValidas = linhasValidas;
		this.linhasComErro = linhasComErro;
		this.linhasDuplicadas = linhasDuplicadas;
		this.turmasCriadas = turmasCriadas;
		this.alunosCriados = alunosCriados;
		this.alunosAtualizados = alunosAtualizados;
		this.alunosSemResponsavel = alunosSemResponsavel;
	}

	public UUID getId() {
		return id;
	}

	public Instant getDataHora() {
		return dataHora;
	}

	public LocalDate getPeriodoInicio() {
		return periodoInicio;
	}

	public LocalDate getPeriodoFim() {
		return periodoFim;
	}

	public String getNomeArquivo() {
		return nomeArquivo;
	}

	public String getUsuario() {
		return usuario;
	}

	public int getTotalDeLinhas() {
		return totalDeLinhas;
	}

	public int getLinhasValidas() {
		return linhasValidas;
	}

	public int getLinhasComErro() {
		return linhasComErro;
	}

	public int getLinhasDuplicadas() {
		return linhasDuplicadas;
	}

	public int getTurmasCriadas() {
		return turmasCriadas;
	}

	public int getAlunosCriados() {
		return alunosCriados;
	}

	public int getAlunosAtualizados() {
		return alunosAtualizados;
	}

	public int getAlunosSemResponsavel() {
		return alunosSemResponsavel;
	}

}
