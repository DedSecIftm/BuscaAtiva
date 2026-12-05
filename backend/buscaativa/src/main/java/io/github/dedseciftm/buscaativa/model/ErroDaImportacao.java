package io.github.dedseciftm.buscaativa.model;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Linha da planilha que não entrou na importação, com o motivo. Fica gravada para consulta posterior. */
@Entity
@Table(name = "erro_importacao", indexes = @Index(columnList = "id_importacao"))
public class ErroDaImportacao {

	public static final int MENSAGEM_MAX = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_importacao", nullable = false)
	private Importacao importacao;

	@Column(nullable = false)
	private int numeroDaLinha;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoDeErro tipo;

	@Column(nullable = false, length = MENSAGEM_MAX)
	private String mensagem;

	protected ErroDaImportacao() {
	}

	public ErroDaImportacao(Importacao importacao, int numeroDaLinha, TipoDeErro tipo, String mensagem) {
		this.importacao = importacao;
		this.numeroDaLinha = numeroDaLinha;
		this.tipo = tipo;
		// A mensagem repete o valor da célula, que pode ser longo; corta para caber na coluna.
		this.mensagem = mensagem.length() > MENSAGEM_MAX ? mensagem.substring(0, MENSAGEM_MAX - 1) + "…" : mensagem;
	}

	public UUID getId() {
		return id;
	}

	public int getNumeroDaLinha() {
		return numeroDaLinha;
	}

	public TipoDeErro getTipo() {
		return tipo;
	}

	public String getMensagem() {
		return mensagem;
	}

}
