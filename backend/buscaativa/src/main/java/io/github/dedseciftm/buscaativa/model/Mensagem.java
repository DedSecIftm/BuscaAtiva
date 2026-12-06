package io.github.dedseciftm.buscaativa.model;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;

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
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Mensagem a ser enviada ao responsável de um aluno por causa de uma regra de irregularidade. */
@Entity
@Table(name = "mensagem", indexes = {
		@Index(name = "idx_mensagem_aluno", columnList = "id_aluno"),
		@Index(name = "idx_mensagem_regra", columnList = "id_regra"),
		@Index(name = "idx_mensagem_status", columnList = "status") })
public class Mensagem {

	public static final int CONTEUDO_MAX = 1000;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_aluno", nullable = false)
	private Aluno aluno;

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_regra", nullable = false)
	private RegraIrregularidade regra;

	@NotBlank
	@Size(max = CONTEUDO_MAX)
	@Column(nullable = false, length = CONTEUDO_MAX)
	private String conteudo;

	@NotNull
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusMensagem status = StatusMensagem.PENDENTE;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	// Cópia dos dados do responsável no momento do registro: o histórico não muda se o cadastro for editado depois.
	@Column(length = 100)
	private String destinatarioNome;

	@Column(length = 20)
	private String destinatarioGrauParentesco;

	@Column(length = 20)
	private String destinatarioTelefone;

	/** Preenchida quando a mensagem passa para ENVIADA. */
	private Instant enviadoEm;

	protected Mensagem() {
	}

	public Mensagem(Aluno aluno, RegraIrregularidade regra, String conteudo) {
		this.aluno = aluno;
		this.regra = regra;
		this.conteudo = conteudo;
	}

	public Mensagem(Aluno aluno, RegraIrregularidade regra, String conteudo, Responsavel destinatario) {
		this(aluno, regra, conteudo);
		if (destinatario != null) {
			this.destinatarioNome = destinatario.getNome();
			this.destinatarioGrauParentesco = destinatario.getGrauParentesco();
			this.destinatarioTelefone = destinatario.getTelefone();
		}
	}

	/** Muda o status e registra a data de envio ao passar para ENVIADA; o chamador confere a transição. */
	public void mudarStatus(StatusMensagem novo, Instant agora) {
		if (novo == StatusMensagem.ENVIADA) {
			this.enviadoEm = agora;
		}
		this.status = novo;
	}

	public UUID getId() {
		return id;
	}

	public Aluno getAluno() {
		return aluno;
	}

	public RegraIrregularidade getRegra() {
		return regra;
	}

	public String getConteudo() {
		return conteudo;
	}

	public StatusMensagem getStatus() {
		return status;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public String getDestinatarioNome() {
		return destinatarioNome;
	}

	public String getDestinatarioGrauParentesco() {
		return destinatarioGrauParentesco;
	}

	public String getDestinatarioTelefone() {
		return destinatarioTelefone;
	}

	public Instant getEnviadoEm() {
		return enviadoEm;
	}

}
