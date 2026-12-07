package io.github.dedseciftm.buscaativa.aluno;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** CRUD de turmas pela API; edição e exclusão só para ADMIN. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class CadastroDeTurmasTests {

	@Autowired
	private MockMvc mvc;

	private static String json(String id, String ano, String nivel, String tipo, String periodo) {
		return """
				{ "idTurma": "%s", "ano": %s, "nivelEscolar": %s, "tipoEnsino": %s, "periodo": %s }
				""".formatted(id, ano, nivel, tipo, periodo);
	}

	@Test
	void cadastraTurmaComTodosOsCampos() throws Exception {
		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON)
			.content(json(" T-100 ", "2", "\"MEDIO\"", "\" REG 1 \"", "\"TARDE\"")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.idTurma").value("T-100"))
			.andExpect(jsonPath("$.ano").value(2))
			.andExpect(jsonPath("$.nivelEscolar").value("MEDIO"))
			.andExpect(jsonPath("$.tipoEnsino").value("REG 1"))
			.andExpect(jsonPath("$.periodo").value("TARDE"));

		mvc.perform(get("/api/turmas")).andExpect(jsonPath("$[?(@.idTurma == 'T-100')]").exists());
	}

	@Test
	void tipoDeEnsinoEPeriodoSaoOpcionais() throws Exception {
		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON)
			.content(json("T-101", "1", "\"FUNDAMENTAL\"", "\"\"", "null")))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.tipoEnsino").doesNotExist())
			.andExpect(jsonPath("$.periodo").doesNotExist());
	}

	@Test
	void codigoRepetidoRetorna409() throws Exception {
		var corpo = json("T-102", "1", "\"MEDIO\"", "null", "null");
		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON).content(corpo))
			.andExpect(status().isCreated());

		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON).content(corpo))
			.andExpect(status().isConflict());
	}

	@Test
	void camposInvalidosRetornam400ComOErroDeCadaCampo() throws Exception {
		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON)
			.content(json("", "10", "null", "null", "null")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.idTurma").exists())
			.andExpect(jsonPath("$.erros.ano").exists())
			.andExpect(jsonPath("$.erros.nivelEscolar").exists());

		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON)
			.content(json("1234567890123", "1", "\"MEDIO\"", "null", "null")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.idTurma").exists());
	}

	@Test
	void buscaTurmaPeloCodigo() throws Exception {
		criar("T-110");
		mvc.perform(get("/api/turmas/T-110"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.nivelEscolar").value("MEDIO"));

		mvc.perform(get("/api/turmas/NAO-EXISTE")).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void administradorEditaTurma() throws Exception {
		criar("T-111");
		mvc.perform(put("/api/turmas/T-111").contentType(MediaType.APPLICATION_JSON)
			.content("""
					{ "ano": 3, "nivelEscolar": "FUNDAMENTAL", "tipoEnsino": " REG 2 ", "periodo": "NOITE" }
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.idTurma").value("T-111"))
			.andExpect(jsonPath("$.ano").value(3))
			.andExpect(jsonPath("$.nivelEscolar").value("FUNDAMENTAL"))
			.andExpect(jsonPath("$.tipoEnsino").value("REG 2"))
			.andExpect(jsonPath("$.periodo").value("NOITE"));
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void edicaoValidaOsCamposEAExistenciaDaTurma() throws Exception {
		criar("T-112");
		mvc.perform(put("/api/turmas/T-112").contentType(MediaType.APPLICATION_JSON)
			.content("{ \"ano\": 0, \"nivelEscolar\": null }"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.ano").exists())
			.andExpect(jsonPath("$.erros.nivelEscolar").exists());

		mvc.perform(put("/api/turmas/NAO-EXISTE").contentType(MediaType.APPLICATION_JSON)
			.content("{ \"ano\": 1, \"nivelEscolar\": \"MEDIO\" }"))
			.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void administradorExcluiTurmaVazia() throws Exception {
		criar("T-113");
		mvc.perform(delete("/api/turmas/T-113")).andExpect(status().isNoContent());
		mvc.perform(get("/api/turmas/T-113")).andExpect(status().isNotFound());
		mvc.perform(delete("/api/turmas/T-113")).andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(roles = "ADMIN")
	void turmaComAlunosNaoPodeSerExcluida() throws Exception {
		criar("T-114");
		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON)
			.content("{ \"idDoAluno\": \"A-114\", \"nome\": \"Aluno Teste\", \"idTurma\": \"T-114\" }"))
			.andExpect(status().isCreated());

		mvc.perform(delete("/api/turmas/T-114"))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("A turma T-114 tem 1 aluno e não pode ser excluída."));
	}

	@Test
	void usuarioComumNaoEditaNemExcluiTurma() throws Exception {
		criar("T-115");
		mvc.perform(put("/api/turmas/T-115").contentType(MediaType.APPLICATION_JSON)
			.content("{ \"ano\": 1, \"nivelEscolar\": \"MEDIO\" }"))
			.andExpect(status().isForbidden());
		mvc.perform(delete("/api/turmas/T-115")).andExpect(status().isForbidden());
		mvc.perform(get("/api/turmas/T-115")).andExpect(status().isOk());
	}

	private void criar(String id) throws Exception {
		mvc.perform(post("/api/turmas").contentType(MediaType.APPLICATION_JSON)
			.content(json(id, "1", "\"MEDIO\"", "null", "null")))
			.andExpect(status().isCreated());
	}

}
