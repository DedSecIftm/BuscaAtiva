package io.github.dedseciftm.buscaativa.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Texto reaproveitável para as mensagens enviadas quando uma regra de irregularidade é atingida. */
@Entity
@Table(name = "modelo_mensagem", indexes = @Index(name = "idx_modelo_regra", columnList = "id_regra"))
public class ModeloMensagem {

	public static final int TITULO_MAX = 100;
	public static final int CONTEUDO_MAX = 1000;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@NotBlank
	@Size(max = TITULO_MAX)
	@Column(nullable = false, length = TITULO_MAX)
	private String titulo;

	@NotBlank
	@Size(max = CONTEUDO_MAX)
	@Column(nullable = false, length = CONTEUDO_MAX)
	private String conteudo;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_regra", nullable = false)
	private RegraIrregularidade regra;

	@Column(nullable = false)
	private boolean ativo = true;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	protected ModeloMensagem() {
	}

	public ModeloMensagem(String titulo, String conteudo, RegraIrregularidade regra) {
		this.titulo = titulo;
		this.conteudo = conteudo;
		this.regra = regra;
	}

	public UUID getId() {
		return id;
	}

	public String getTitulo() {
		return titulo;
	}

	public void setTitulo(String titulo) {
		this.titulo = titulo;
	}

	public String getConteudo() {
		return conteudo;
	}

	public void setConteudo(String conteudo) {
		this.conteudo = conteudo;
	}

	public RegraIrregularidade getRegra() {
		return regra;
	}

	public void setRegra(RegraIrregularidade regra) {
		this.regra = regra;
	}

	public boolean isAtivo() {
		return ativo;
	}

	public void setAtivo(boolean ativo) {
		this.ativo = ativo;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

}
