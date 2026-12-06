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

	/** Identificador da mensagem no provedor (por exemplo, o id do WhatsApp), para acompanhar a entrega. */
	@Column(length = 100)
	private String idNoProvedor;

	/** Motivo da última tentativa que não deu certo; some quando o envio é concluído. */
	@Column(length = 300)
	private String erroDeEnvio;

	@Column(nullable = false, columnDefinition = "integer default 0")
	private int tentativasDeEnvio;

	private Instant ultimaTentativaEm;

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

	/** Registra que o provedor aceitou a mensagem. */
	public void registrarEnvio(String idNoProvedor, Instant agora) {
		mudarStatus(StatusMensagem.ENVIADA, agora);
		this.idNoProvedor = idNoProvedor;
		this.erroDeEnvio = null;
		this.tentativasDeEnvio++;
		this.ultimaTentativaEm = agora;
	}

	/**
	 * Registra uma tentativa que não deu certo. Se for definitiva, ou se as tentativas acabaram, a mensagem vai para
	 * FALHA; senão continua PENDENTE para uma nova tentativa.
	 */
	public void registrarFalha(String erro, boolean definitiva, int maximoDeTentativas, Instant agora) {
		this.tentativasDeEnvio++;
		this.ultimaTentativaEm = agora;
		this.erroDeEnvio = cortar(erro);
		if (definitiva || tentativasDeEnvio >= maximoDeTentativas) {
			mudarStatus(StatusMensagem.FALHA, agora);
		}
	}

	/** Anota um problema de configuração: não conta como tentativa e a mensagem segue pendente. */
	public void registrarProblemaDeConfiguracao(String erro) {
		this.erroDeEnvio = cortar(erro);
	}

	private static String cortar(String texto) {
		return texto == null ? null : texto.substring(0, Math.min(texto.length(), 300));
	}

	public String getIdNoProvedor() {
		return idNoProvedor;
	}

	public String getErroDeEnvio() {
		return erroDeEnvio;
	}

	public int getTentativasDeEnvio() {
		return tentativasDeEnvio;
	}

	public Instant getUltimaTentativaEm() {
		return ultimaTentativaEm;
	}

	public Instant getEnviadoEm() {
		return enviadoEm;
	}

}
