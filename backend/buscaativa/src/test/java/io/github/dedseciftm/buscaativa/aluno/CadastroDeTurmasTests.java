package io.github.dedseciftm.buscaativa.aluno;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

/** Cadastro manual de turmas pela API. */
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

}
