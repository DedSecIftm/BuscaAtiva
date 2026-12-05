package io.github.dedseciftm.buscaativa.fila;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.Responsavel;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Usa o banco do docker-compose; cada teste é desfeito ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class FilasDeProcessamentoTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private TurmaRepository turmas;

	@Autowired
	private AlunoRepository alunos;

	@Autowired
	private ResponsavelRepository responsaveis;

	@Autowired
	private PendenciaService service;

	@Autowired
	private PendenciaRepository pendencias;

	@Autowired
	private TransactionTemplate transacao;

	private Aluno semResponsavel;
	private Aluno comResponsavel;

	@BeforeEach
	void criaAlunos() {
		var turma = turmas.save(new Turma("F-TURMA", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		semResponsavel = alunos.save(new Aluno("F-SEM", turma, "Sem Responsavel"));
		comResponsavel = alunos.save(new Aluno("F-COM", turma, "Com Responsavel"));
		responsaveis.save(new Responsavel(comResponsavel, "Ana", "Mãe", "34999991234", null));
	}

	private void registra(int faltas) {
		service.registrar(List.of(new DadosDaPendencia(semResponsavel, faltas, new BigDecimal("80.00")),
				new DadosDaPendencia(comResponsavel, faltas, new BigDecimal("90.00"))));
	}

	@Test
	void cadaAlunoVaiParaAFilaCerta() {
		registra(3);

		assertThat(pendencias.findByAlunoIdDoAluno("F-SEM")).get()
			.extracting(Pendencia::getStatus)
			.isEqualTo(StatusDaPendencia.AGUARDANDO_RESPONSAVEL);
		assertThat(pendencias.findByAlunoIdDoAluno("F-COM")).get()
			.extracting(Pendencia::getStatus)
			.isEqualTo(StatusDaPendencia.NA_FILA_DE_ENVIO);
	}

	@Test
	void reimportarReaproveitaAPendenciaDoAlunoComOsDadosNovos() {
		registra(3);
		registra(7);

		assertThat(pendencias.findAllByAlunoIdDoAlunoIn(List.of("F-SEM", "F-COM"))).hasSize(2)
			.allSatisfy(p -> assertThat(p.getFaltas()).isEqualTo(7));
	}

	@Test
	void cadastrarResponsavelMoveOAlunoParaAFilaDeEnvio() throws Exception {
		registra(3);

		mvc.perform(get("/api/pendencias?status=AGUARDANDO_RESPONSAVEL"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.itens[?(@.idDoAluno == 'F-SEM')]", hasSize(1)));

		mvc.perform(post("/api/alunos/F-SEM/responsaveis").contentType(MediaType.APPLICATION_JSON).content("""
				{ "nome": "Bia", "grauParentesco": "Tia", "telefone": "34988887777" }
				"""))
			.andExpect(status().isCreated());

		mvc.perform(get("/api/pendencias?status=AGUARDANDO_RESPONSAVEL"))
			.andExpect(jsonPath("$.itens[?(@.idDoAluno == 'F-SEM')]", hasSize(0)));
		mvc.perform(get("/api/pendencias?status=NA_FILA_DE_ENVIO"))
			.andExpect(jsonPath("$.itens[?(@.idDoAluno == 'F-SEM')]", hasSize(1)));
	}

	/** Etapa de teste: anota o que foi executado e pode ser mandada falhar. */
	private static class EtapaDeTeste implements EtapaDeProcessamento {

		private final String nome;

		private final List<String> execucoes;

		boolean falha;

		EtapaDeTeste(String nome, List<String> execucoes) {
			this.nome = nome;
			this.execucoes = execucoes;
		}

		@Override
		public String nome() {
			return nome;
		}

		@Override
		public void executar(ContextoDoProcessamento contexto) throws Exception {
			if (falha) {
				throw new Exception("serviço fora do ar");
			}
			execucoes.add(nome + ":" + contexto.aluno().getIdDoAluno() + ":" + contexto.responsaveis().size());
		}

	}

	private ProcessadorDaFilaDeEnvio processadorCom(EtapaDeProcessamento... etapas) {
		return new ProcessadorDaFilaDeEnvio(pendencias, responsaveis, List.of(etapas), transacao);
	}

	private Pendencia pendenciaDe(String idDoAluno) {
		return pendencias.findByAlunoIdDoAluno(idDoAluno).orElseThrow();
	}

	@Test
	void processadorExecutaTodasAsEtapasNaOrdemEConcluiOAluno() {
		registra(3);
		var execucoes = new ArrayList<String>();

		processadorCom(new EtapaDeTeste("whatsapp", execucoes), new EtapaDeTeste("email", execucoes)).processar();

		assertThat(execucoes).containsExactly("whatsapp:F-COM:1", "email:F-COM:1");
		assertThat(pendenciaDe("F-COM").getStatus()).isEqualTo(StatusDaPendencia.ENVIADA);
		assertThat(pendenciaDe("F-COM").getEtapasConcluidas()).containsExactly("whatsapp", "email");
		// Quem não tem responsável não é processado.
		assertThat(pendenciaDe("F-SEM").getStatus()).isEqualTo(StatusDaPendencia.AGUARDANDO_RESPONSAVEL);
	}

	@Test
	void falhaNaSegundaEtapaVaiParaFalhasENovaTentativaPulaAPrimeira() {
		registra(3);
		var execucoes = new ArrayList<String>();
		var whatsapp = new EtapaDeTeste("whatsapp", execucoes);
		var email = new EtapaDeTeste("email", execucoes);
		email.falha = true;
		var processador = processadorCom(whatsapp, email);

		processador.processar();

		var falhou = pendenciaDe("F-COM");
		assertThat(falhou.getStatus()).isEqualTo(StatusDaPendencia.FALHOU);
		assertThat(falhou.getErro()).contains("email").contains("serviço fora do ar");
		assertThat(falhou.getEtapasConcluidas()).containsExactly("whatsapp");

		email.falha = false;
		service.reenfileirar(falhou.getId());
		processador.processar();

		// O WhatsApp não é enviado de novo: só o e-mail roda na segunda tentativa.
		assertThat(execucoes).containsExactly("whatsapp:F-COM:1", "email:F-COM:1");
		assertThat(pendenciaDe("F-COM").getStatus()).isEqualTo(StatusDaPendencia.ENVIADA);
		assertThat(pendenciaDe("F-COM").getErro()).isNull();
	}

	@Test
	void alunoQueFicouSemResponsavelVoltaParaAEsperaSemRodarEtapas() {
		registra(3);
		responsaveis.deleteAll(responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc("F-COM"));
		var execucoes = new ArrayList<String>();

		processadorCom(new EtapaDeTeste("whatsapp", execucoes)).processar();

		assertThat(execucoes).isEmpty();
		assertThat(pendenciaDe("F-COM").getStatus()).isEqualTo(StatusDaPendencia.AGUARDANDO_RESPONSAVEL);
	}

	@Test
	void reimportarDepoisDeProcessadoRecomecaDoZero() {
		registra(3);
		processadorCom(new EtapaDeTeste("whatsapp", new ArrayList<>())).processar();
		assertThat(pendenciaDe("F-COM").getEtapasConcluidas()).isNotEmpty();

		registra(9);

		var pendencia = pendenciaDe("F-COM");
		assertThat(pendencia.getStatus()).isEqualTo(StatusDaPendencia.NA_FILA_DE_ENVIO);
		assertThat(pendencia.getEtapasConcluidas()).isEmpty();
	}

	@Test
	void duasEtapasComOMesmoNomeSaoRecusadas() {
		var execucoes = new ArrayList<String>();

		org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
				() -> processadorCom(new EtapaDeTeste("x", execucoes), new EtapaDeTeste("x", execucoes)));
	}

	@Test
	void resumoContaCadaFilaIncluindoAsVazias() throws Exception {
		registra(3);

		mvc.perform(get("/api/pendencias/resumo"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.AGUARDANDO_RESPONSAVEL").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
			.andExpect(jsonPath("$.NA_FILA_DE_ENVIO").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
			.andExpect(jsonPath("$.FALHOU").value(0))
			.andExpect(jsonPath("$.ENVIADA").value(0));
	}

	@Test
	void itemPodeSerRetiradoDaFila() throws Exception {
		registra(3);
		var id = pendenciaDe("F-SEM").getId();

		mvc.perform(delete("/api/pendencias/" + id)).andExpect(status().isNoContent());

		assertThat(pendencias.findByAlunoIdDoAluno("F-SEM")).isEmpty();
		mvc.perform(delete("/api/pendencias/" + id)).andExpect(status().isNotFound());
	}

	@Test
	void soEhPossivelTentarDeNovoOQueFalhou() throws Exception {
		registra(3);
		var id = pendenciaDe("F-COM").getId();

		mvc.perform(post("/api/pendencias/" + id + "/reenfileirar")).andExpect(status().isConflict());

		pendenciaDe("F-COM").falhar("deu ruim");
		mvc.perform(post("/api/pendencias/" + id + "/reenfileirar"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("NA_FILA_DE_ENVIO"));
	}

}
