package io.github.dedseciftm.buscaativa.mensagem;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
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
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Listagem de mensagens: páginas de 30, filtros por aluno, período e status, e dados do destinatário. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class ConsultaDeMensagensTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private TurmaRepository turmas;
	@Autowired
	private AlunoRepository alunos;
	@Autowired
	private RegraRepository regras;
	@Autowired
	private ResponsavelRepository responsaveis;
	@Autowired
	private MensagemRepository mensagens;
	@Autowired
	private EntityManager em;

	private Aluno maria;
	private Aluno joao;
	private RegraIrregularidade regra;

	@BeforeEach
	void dados() {
		mensagens.deleteAll();
		var turma = turmas.save(new Turma("CM-T1", 2026, NivelEscolar.MEDIO, "REG 1", null));
		maria = alunos.save(new Aluno("CM-1", turma, "Maria da Silva"));
		joao = alunos.save(new Aluno("CM-2", turma, "João Pereira"));
		regra = regras.save(new RegraIrregularidade("Cenário CM", TipoRegra.SEGUIDAS, 3, null));
		responsaveis.save(new Responsavel(maria, "Ana da Silva", "Mãe", "34999990000", null));
	}

	private Mensagem registra(Aluno aluno, StatusMensagem status, String conteudo) {
		var m = new Mensagem(aluno, regra, conteudo);
		if (status != StatusMensagem.PENDENTE) {
			m.mudarStatus(status, java.time.Instant.now());
		}
		return mensagens.saveAndFlush(m);
	}

	@Test
	void respostaTrazAlunoTurmaCenarioConteudoESituacao() throws Exception {
		registra(maria, StatusMensagem.PENDENTE, "Seu filho faltou.");
		mvc.perform(get("/api/mensagens"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].nomeDoAluno").value("Maria da Silva"))
			.andExpect(jsonPath("$.itens[0].idTurma").value("CM-T1"))
			.andExpect(jsonPath("$.itens[0].nomeDaRegra").value("Cenário CM"))
			.andExpect(jsonPath("$.itens[0].conteudo").value("Seu filho faltou."))
			.andExpect(jsonPath("$.itens[0].status").value("PENDENTE"));
	}

	@Test
	void mensagemCriadaPelaApiGuardaODestinatarioDoAluno() throws Exception {
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON).content(
				"{ \"idDoAluno\": \"CM-1\", \"idRegra\": \"%s\", \"conteudo\": \"Oi\" }".formatted(regra.getId())))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.destinatario.nome").value("Ana da Silva"))
			.andExpect(jsonPath("$.destinatario.grauParentesco").value("Mãe"))
			.andExpect(jsonPath("$.destinatario.telefone").value("34999990000"));
		mvc.perform(post("/api/mensagens").contentType(MediaType.APPLICATION_JSON).content(
				"{ \"idDoAluno\": \"CM-2\", \"idRegra\": \"%s\", \"conteudo\": \"Oi\" }".formatted(regra.getId())))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.destinatario").doesNotExist());
	}

	@Test
	void destinatarioNaoMudaQuandoOCadastroEEditadoDepois() throws Exception {
		registra(maria, StatusMensagem.PENDENTE, "Oi");
		mensagens.deleteAll();
		var m = mensagens.saveAndFlush(new Mensagem(maria, regra, "Oi", responsaveis.findAll().get(0)));
		em.createQuery("update Responsavel r set r.nome = 'Outro Nome'").executeUpdate();
		em.clear();
		mvc.perform(get("/api/mensagens/" + m.getId())).andExpect(jsonPath("$.destinatario.nome").value("Ana da Silva"));
	}

	@Test
	void filtraPorStatusEPorAluno() throws Exception {
		registra(maria, StatusMensagem.PENDENTE, "A");
		registra(maria, StatusMensagem.CANCELADA, "B");
		registra(joao, StatusMensagem.PENDENTE, "C");

		mvc.perform(get("/api/mensagens").param("status", "PENDENTE")).andExpect(jsonPath("$.total").value(2));
		mvc.perform(get("/api/mensagens").param("busca", "maria")).andExpect(jsonPath("$.total").value(2));
		mvc.perform(get("/api/mensagens").param("busca", "cm-2")).andExpect(jsonPath("$.total").value(1));
		mvc.perform(get("/api/mensagens").param("busca", "maria").param("status", "CANCELADA"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].conteudo").value("B"));
		mvc.perform(get("/api/mensagens").param("busca", "%")).andExpect(jsonPath("$.total").value(0));
	}

	@Test
	void filtraPorPeriodoIncluindoOsDoisDias() throws Exception {
		registra(maria, StatusMensagem.PENDENTE, "Hoje");
		var hoje = LocalDate.now(ZoneId.systemDefault());

		mvc.perform(get("/api/mensagens").param("de", hoje.toString()).param("ate", hoje.toString()))
			.andExpect(jsonPath("$.total").value(1));
		mvc.perform(get("/api/mensagens").param("de", hoje.plusDays(1).toString()))
			.andExpect(jsonPath("$.total").value(0));
		mvc.perform(get("/api/mensagens").param("ate", hoje.minusDays(1).toString()))
			.andExpect(jsonPath("$.total").value(0));
		mvc.perform(get("/api/mensagens").param("de", hoje.minusDays(5).toString()))
			.andExpect(jsonPath("$.total").value(1));
	}

	@Test
	void periodoInvertidoOuInvalidoDa400() throws Exception {
		mvc.perform(get("/api/mensagens").param("de", "2026-12-10").param("ate", "2026-12-01"))
			.andExpect(status().isBadRequest());
		mvc.perform(get("/api/mensagens").param("de", "ontem")).andExpect(status().isBadRequest());
	}

	@Test
	void vemEmPaginasDeTrintaDasMaisRecentes() throws Exception {
		for (int i = 0; i < 35; i++) {
			registra(maria, StatusMensagem.PENDENTE, "Msg " + i);
		}
		mvc.perform(get("/api/mensagens"))
			.andExpect(jsonPath("$.itens", hasSize(30)))
			.andExpect(jsonPath("$.total").value(35))
			.andExpect(jsonPath("$.totalDePaginas").value(2));
		mvc.perform(get("/api/mensagens").param("pagina", "1")).andExpect(jsonPath("$.itens", hasSize(5)));
	}

}
