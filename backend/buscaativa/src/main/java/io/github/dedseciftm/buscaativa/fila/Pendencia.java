package io.github.dedseciftm.buscaativa.fila;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Aluno;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Item das filas de processamento: uma por aluno. Guarda as faltas e o percentual da última importação ("congelados")
 * para a mensagem refletir o dia da planilha, e não o estado de quando for enviada.
 */
@Entity
@Table(name = "pendencia")
public class Pendencia {

	public static final int ERRO_MAX = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.UUID)
	private UUID id;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "id_aluno", nullable = false, unique = true)
	private Aluno aluno;

	@Column(nullable = false)
	private int faltas;

	@Column(nullable = false, precision = 5, scale = 2)
	private BigDecimal percentualPresenca;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private StatusDaPendencia status;

	@Column(nullable = false)
	private Instant criadoEm;

	@Column(nullable = false)
	private Instant atualizadoEm;

	/** Por que o processamento falhou, quando o status é {@link StatusDaPendencia#FALHOU}. */
	@Column(length = ERRO_MAX)
	private String erro;

	/** Nomes das etapas já concluídas, separados por vírgula. Uma coluna só evita uma consulta extra por pendência. */
	@Column(length = 1000)
	private String etapasConcluidas;

	protected Pendencia() {
	}

	public Pendencia(Aluno aluno, int faltas, BigDecimal percentualPresenca, StatusDaPendencia status) {
		this.aluno = aluno;
		this.criadoEm = Instant.now();
		atualizar(faltas, percentualPresenca, status);
	}

	/**
	 * Reaproveita a pendência do aluno com os dados de uma nova importação. Como os dados mudaram, o processamento
	 * recomeça do zero: o erro e as etapas já feitas são esquecidos.
	 */
	public void atualizar(int faltas, BigDecimal percentualPresenca, StatusDaPendencia status) {
		this.faltas = faltas;
		this.percentualPresenca = percentualPresenca;
		this.status = status;
		this.erro = null;
		this.etapasConcluidas = null;
		this.atualizadoEm = Instant.now();
	}

	public void mudarStatus(StatusDaPendencia status) {
		this.status = status;
		this.atualizadoEm = Instant.now();
	}

	public void registrarEtapaConcluida(String etapa) {
		var etapas = getEtapasConcluidas();
		if (etapas.add(etapa)) {
			this.etapasConcluidas = String.join(",", etapas);
			this.atualizadoEm = Instant.now();
		}
	}

	public void concluir() {
		this.erro = null;
		mudarStatus(StatusDaPendencia.ENVIADA);
	}

	public void falhar(String motivo) {
		this.erro = motivo == null ? null : motivo.substring(0, Math.min(motivo.length(), ERRO_MAX));
		mudarStatus(StatusDaPendencia.FALHOU);
	}

	/** Volta a pendência que falhou para a fila; as etapas que já deram certo continuam marcadas e serão puladas. */
	public void reenfileirar() {
		this.erro = null;
		mudarStatus(StatusDaPendencia.NA_FILA_DE_ENVIO);
	}

	public Set<String> getEtapasConcluidas() {
		var etapas = new LinkedHashSet<String>();
		if (etapasConcluidas != null && !etapasConcluidas.isBlank()) {
			etapas.addAll(Arrays.asList(etapasConcluidas.split(",")));
		}
		return etapas;
	}

	public String getErro() {
		return erro;
	}

	public UUID getId() {
		return id;
	}

	public Aluno getAluno() {
		return aluno;
	}

	public int getFaltas() {
		return faltas;
	}

	public BigDecimal getPercentualPresenca() {
		return percentualPresenca;
	}

	public StatusDaPendencia getStatus() {
		return status;
	}

	public Instant getCriadoEm() {
		return criadoEm;
	}

	public Instant getAtualizadoEm() {
		return atualizadoEm;
	}

}
