package io.github.dedseciftm.buscaativa.comunicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import io.github.dedseciftm.buscaativa.fila.Pendencia;
import io.github.dedseciftm.buscaativa.fila.PendenciaRepository;
import io.github.dedseciftm.buscaativa.fila.StatusDaPendencia;
import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.Responsavel;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class EnvioDeMensagemTests {

	@MockitoBean
	private ServicoComunicacao comunicacao;

	@Autowired
	private EnvioDeMensagemService servico;
	@Autowired
	private MockMvc mvc;
	@Autowired
	private TurmaRepository turmas;
	@Autowired
	private AlunoRepository alunos;
	@Autowired
	private ResponsavelRepository responsaveis;
	@Autowired
	private RegraRepository regras;
	@Autowired
	private MensagemRepository mensagens;

	@Autowired
	private PendenciaRepository pendencias;

	private Turma turma;
	private RegraIrregularidade regra;

	@BeforeEach
	void prepara() {
		mensagens.deleteAll();
		regras.deleteAll();
		turma = turmas.save(new Turma("C-TURMA", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		regra = regras.save(new RegraIrregularidade("Regra C", TipoRegra.SEGUIDAS, 3, null));
		when(comunicacao.nome()).thenReturn("falso");
	}

	private Mensagem pendente(String idAluno, String telefone) {
		var aluno = alunos.save(new Aluno(idAluno, turma, "Aluno " + idAluno));
		if (telefone != null) {
			responsaveis.save(new Responsavel(aluno, "Responsável", "Mãe", telefone, null));
		}
		return mensagens.save(new Mensagem(aluno, regra, "Olá, responsável."));
	}

	@Test
	void envioComSucessoMarcaComoEnviadaEGuardaOIdDoProvedor() {
		var mensagem = pendente("C-1", "(34) 99999-1234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.enviada("WA-1"));

		var tentativa = servico.enviar(mensagem.getId());

		assertThat(tentativa.mensagem().status()).isEqualTo(StatusMensagem.ENVIADA);
		var salva = mensagens.findById(mensagem.getId()).orElseThrow();
		assertThat(salva.getIdNoProvedor()).isEqualTo("WA-1");
		assertThat(salva.getTentativasDeEnvio()).isEqualTo(1);
		assertThat(salva.getEnviadoEm()).isNotNull();
		// O telefone chega ao provedor já normalizado.
		verify(comunicacao).enviar(new MensagemParaEnvio("5534999991234", "Olá, responsável.", mensagem.getId().toString()));
	}

	@Test
	void alunoSemResponsavelFalhaSemChamarOProvedor() {
		var mensagem = pendente("C-2", null);

		var tentativa = servico.enviar(mensagem.getId());

		assertThat(tentativa.mensagem().status()).isEqualTo(StatusMensagem.FALHA);
		assertThat(mensagens.findById(mensagem.getId()).orElseThrow().getErroDeEnvio()).contains("responsável");
		verify(comunicacao, never()).enviar(any());
	}

	@Test
	void telefoneInvalidoFalhaSemChamarOProvedor() {
		var mensagem = pendente("C-3", "123");

		assertThat(servico.enviar(mensagem.getId()).mensagem().status()).isEqualTo(StatusMensagem.FALHA);
		verify(comunicacao, never()).enviar(any());
	}

	@Test
	void falhaTemporariaMantemPendenteAteOMaximoDeTentativas() {
		var mensagem = pendente("C-4", "34999991234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.PROVEDOR_INDISPONIVEL, "fora do ar"));

		assertThat(servico.enviar(mensagem.getId()).mensagem().status()).isEqualTo(StatusMensagem.PENDENTE);
		assertThat(servico.enviar(mensagem.getId()).mensagem().status()).isEqualTo(StatusMensagem.PENDENTE);
		var ultima = servico.enviar(mensagem.getId()).mensagem();

		assertThat(ultima.status()).isEqualTo(StatusMensagem.FALHA);
		assertThat(ultima.tentativasDeEnvio()).isEqualTo(3);
		assertThat(ultima.erroDeEnvio()).isEqualTo("fora do ar");
	}

	@Test
	void falhaDefinitivaMarcaFalhaNaPrimeiraTentativa() {
		var mensagem = pendente("C-5", "34999991234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.NUMERO_INVALIDO, "sem WhatsApp"));

		assertThat(servico.enviar(mensagem.getId()).mensagem().status()).isEqualTo(StatusMensagem.FALHA);
	}

	@Test
	void problemaDeConfiguracaoNaoGastaTentativa() {
		var mensagem = pendente("C-6", "34999991234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.NAO_AUTORIZADO, "chave recusada"));

		var depois = servico.enviar(mensagem.getId()).mensagem();

		assertThat(depois.status()).isEqualTo(StatusMensagem.PENDENTE);
		assertThat(depois.tentativasDeEnvio()).isZero();
		assertThat(depois.erroDeEnvio()).isEqualTo("chave recusada");
	}

	private Pendencia naFila(Mensagem mensagem) {
		return pendencias.save(new Pendencia(mensagem.getAluno(), 10, new java.math.BigDecimal("80.00"),
				StatusDaPendencia.NA_FILA_DE_ENVIO));
	}

	@Test
	void pendenciaVaiParaProcessadosQuandoAMensagemEEnviada() {
		var mensagem = pendente("C-20", "34999991234");
		naFila(mensagem);
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.enviada("WA-20"));

		servico.enviar(mensagem.getId());

		var p = pendencias.findByAlunoIdDoAluno("C-20").orElseThrow();
		assertThat(p.getStatus()).isEqualTo(StatusDaPendencia.ENVIADA);
	}

	@Test
	void pendenciaVaiParaFalhasComOMotivoQuandoAMensagemFalhaDeVez() {
		var mensagem = pendente("C-21", "34999991234");
		naFila(mensagem);
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.NUMERO_INVALIDO, "O número não tem WhatsApp."));

		servico.enviar(mensagem.getId());

		var p = pendencias.findByAlunoIdDoAluno("C-21").orElseThrow();
		assertThat(p.getStatus()).isEqualTo(StatusDaPendencia.FALHOU);
		assertThat(p.getErro()).isEqualTo("O número não tem WhatsApp.");
	}

	@Test
	void pendenciaContinuaNaFilaEnquantoHaNovaTentativaOuProblemaDeConfiguracao() {
		var mensagem = pendente("C-22", "34999991234");
		naFila(mensagem);
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.PROVEDOR_INDISPONIVEL, "fora do ar"));
		servico.enviar(mensagem.getId());
		assertThat(pendencias.findByAlunoIdDoAluno("C-22").orElseThrow().getStatus()).isEqualTo(StatusDaPendencia.NA_FILA_DE_ENVIO);

		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.NAO_AUTORIZADO, "chave recusada"));
		servico.enviar(mensagem.getId());
		assertThat(pendencias.findByAlunoIdDoAluno("C-22").orElseThrow().getStatus()).isEqualTo(StatusDaPendencia.NA_FILA_DE_ENVIO);
	}

	@Test
	void naoEnviaMensagemQueNaoEstaPendente() {
		var mensagem = pendente("C-7", "34999991234");
		mensagem.registrarEnvio("X", Instant.now());
		mensagens.saveAndFlush(mensagem);
		var id = mensagem.getId();

		org.assertj.core.api.Assertions.assertThatThrownBy(() -> servico.enviar(id)).isInstanceOf(RuntimeException.class);
		verify(comunicacao, never()).enviar(any());
	}

	@Test
	void selecionaParaEnvioSoPendentesSemTentativaRecente() {
		var nova = pendente("C-8", "34999991234");
		var recente = pendente("C-9", "34999991234");
		recente.registrarFalha("x", false, 3, Instant.now());
		var antiga = pendente("C-10", "34999991234");
		antiga.registrarFalha("x", false, 3, Instant.now().minusSeconds(3600));
		mensagens.flush();

		var ids = mensagens.idsParaEnviar(Instant.now().minusSeconds(300), org.springframework.data.domain.PageRequest.of(0, 10));

		assertThat(ids).contains(nova.getId(), antiga.getId()).doesNotContain(recente.getId());
	}

	@Test
	void endpointEnviaEDevolveAMensagem() throws Exception {
		var mensagem = pendente("C-11", "34999991234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.enviada("WA-9"));

		mvc.perform(post("/api/mensagens/{id}/enviar", mensagem.getId()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("ENVIADA"))
			.andExpect(jsonPath("$.tentativasDeEnvio").value(1));
	}

	@Test
	void endpointResponde409SeOProvedorNaoEstaConfigurado() throws Exception {
		var mensagem = pendente("C-12", "34999991234");
		when(comunicacao.enviar(any())).thenReturn(ResultadoDoEnvio.falha(ResultadoDoEnvio.MotivoDaFalha.NAO_CONFIGURADO, "sem provedor"));

		mvc.perform(post("/api/mensagens/{id}/enviar", mensagem.getId()))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("sem provedor"));
	}

	@Test
	void endpointDeStatusInformaOProvedorEAConexao() throws Exception {
		when(comunicacao.verificarConexao()).thenReturn(EstadoDaConexao.conectado());

		mvc.perform(get("/api/comunicacao/status"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.provedor").value("falso"))
			.andExpect(jsonPath("$.situacao").value("CONECTADO"));
	}

}
