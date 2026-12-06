package io.github.dedseciftm.buscaativa.mensagem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Usa o PostgreSQL temporário dos testes; cada teste é desfeito ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class MensagemControllerTests {

	private static final String ALUNO = "M-ALUNO-1";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private TurmaRepository turmas;

	@Autowired
	private AlunoRepository alunos;

	@Autowired
	private RegraRepository regras;

	@Autowired
	private MensagemRepository mensagens;

	private Aluno aluno;
	private RegraIrregularidade regra;

	@BeforeEach
	void preparaDados() {
		var turma = turmas.save(new Turma("M-TURMA-1", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		aluno = alunos.save(new Aluno(ALUNO, turma, "Maria da Silva"));
		regra = regras.save(new RegraIrregularidade("Faltas seguidas M", TipoRegra.SEGUIDAS, 3, null));
	}

	private String corpo(String idAluno, Object idRegra, String conteudo) {
		return "{ \"idDoAluno\": \"%s\", \"idRegra\": \"%s\", \"conteudo\": \"%s\" }".formatted(idAluno, idRegra,
				conteudo);
	}

	private Mensagem pendente() {
		return mensagens.saveAndFlush(new Mensagem(aluno, regra, "Olá"));
	}

	private void mudar(Mensagem m, String novo, int esperado) throws Exception {
		mvc.perform(patch("/api/mensagens/" + m.getId() + "/status").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"status\": \"" + novo + "\" }")).andExpect(status().is(esperado));
	}

	@Test
	void criaMensagemPendenteSemDataDeEnvio() throws Exception {
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(corpo(ALUNO, regra.getId(), "  Seu filho faltou.  ")))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.idDoAluno").value(ALUNO))
			.andExpect(jsonPath("$.nomeDoAluno").value("Maria da Silva"))
			.andExpect(jsonPath("$.nomeDaRegra").value("Faltas seguidas M"))
			.andExpect(jsonPath("$.conteudo").value("Seu filho faltou."))
			.andExpect(jsonPath("$.status").value("PENDENTE"))
			.andExpect(jsonPath("$.criadoEm").isNotEmpty())
			.andExpect(jsonPath("$.enviadoEm").value(nullValue()));
		assertThat(mensagens.count()).isEqualTo(1);
	}

	@Test
	void recusaDadosInvalidosEReferenciasInexistentes() throws Exception {
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.idDoAluno").exists())
			.andExpect(jsonPath("$.erros.idRegra").exists())
			.andExpect(jsonPath("$.erros.conteudo").exists());
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(corpo("X".repeat(3), regra.getId(), "a".repeat(1001))))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.conteudo").exists());
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(corpo("INEXISTENTE", regra.getId(), "Oi")))
			.andExpect(status().isNotFound());
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(corpo(ALUNO, UUID.randomUUID(), "Oi")))
			.andExpect(status().isNotFound());
	}

	@Test
	void resumoContaCadaSituacaoIncluindoAsVazias() throws Exception {
		mensagens.deleteAll();
		pendente();
		var b = pendente();
		b.mudarStatus(StatusMensagem.CANCELADA, java.time.Instant.now());
		mensagens.saveAndFlush(b);

		mvc.perform(get("/api/mensagens/resumo")).andExpect(status().isOk())
			.andExpect(jsonPath("$.PENDENTE").value(1))
			.andExpect(jsonPath("$.CANCELADA").value(1))
			.andExpect(jsonPath("$.ENVIADA").value(0))
			.andExpect(jsonPath("$.FALHA").value(0));
	}

	@Test
	void consultaPorIdEPorFiltros() throws Exception {
		mensagens.deleteAll();
		var a = pendente();
		var b = pendente();
		b.mudarStatus(StatusMensagem.CANCELADA, java.time.Instant.now());
		mensagens.saveAndFlush(b);

		mvc.perform(get("/api/mensagens/" + a.getId())).andExpect(status().isOk())
			.andExpect(jsonPath("$.status").value("PENDENTE"));
		mvc.perform(get("/api/mensagens/" + UUID.randomUUID())).andExpect(status().isNotFound());
		mvc.perform(get("/api/mensagens")).andExpect(jsonPath("$.itens", hasSize(2)));
		mvc.perform(get("/api/mensagens").param("status", "CANCELADA")).andExpect(jsonPath("$.itens", hasSize(1)));
		mvc.perform(get("/api/mensagens").param("idAluno", ALUNO).param("idRegra", regra.getId().toString()))
			.andExpect(jsonPath("$.itens", hasSize(2)));
		mvc.perform(get("/api/mensagens").param("idAluno", "OUTRO")).andExpect(jsonPath("$.itens", hasSize(0)));
	}

	@Test
	void envioRegistraDataEEntregaConcluiOCiclo() throws Exception {
		var m = pendente();
		mudar(m, "ENVIADA", 200);
		mvc.perform(get("/api/mensagens/" + m.getId())).andExpect(jsonPath("$.enviadoEm").isNotEmpty())
			.andExpect(jsonPath("$.status").value("ENVIADA"));
		mudar(m, "ENTREGUE", 200);
		mudar(m, "FALHA", 409);
	}

	@Test
	void respeitaTransicoesDeStatus() throws Exception {
		var cancelada = pendente();
		mudar(cancelada, "CANCELADA", 200);
		mudar(cancelada, "ENVIADA", 409);

		var m = pendente();
		mudar(m, "ENTREGUE", 409);
		mudar(m, "ENVIADA", 200);
		mudar(m, "CANCELADA", 409);
		mudar(m, "PENDENTE", 409);

		mvc.perform(patch("/api/mensagens/" + m.getId() + "/status").contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
			.andExpect(status().isBadRequest());
		mvc.perform(patch("/api/mensagens/" + UUID.randomUUID() + "/status").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"status\": \"ENVIADA\" }"))
			.andExpect(status().isNotFound());
	}

	@Test
	@WithAnonymousUser
	void semLoginRetorna401() throws Exception {
		mvc.perform(get("/api/mensagens")).andExpect(status().isUnauthorized());
	}

}
