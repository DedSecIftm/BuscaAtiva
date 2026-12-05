package io.github.dedseciftm.buscaativa.aluno;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import io.github.dedseciftm.buscaativa.fila.DadosDaPendencia;
import io.github.dedseciftm.buscaativa.fila.PendenciaRepository;
import io.github.dedseciftm.buscaativa.fila.PendenciaService;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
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
import org.springframework.transaction.annotation.Transactional;

/** Cadastro, edição e inativação de alunos pela API. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class CadastroDeAlunosTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private TurmaRepository turmas;

	@Autowired
	private AlunoRepository alunos;

	@Autowired
	private PendenciaService pendenciaService;

	@Autowired
	private PendenciaRepository pendencias;

	@BeforeEach
	void criaTurmas() {
		turmas.save(new Turma("C-T1", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		turmas.save(new Turma("C-T2", 2026, NivelEscolar.MEDIO, "REG 2", Periodo.TARDE));
	}

	private void cadastra(String id, String nome, String turma) throws Exception {
		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": "%s", "nome": "%s", "idTurma": "%s" }
				""".formatted(id, nome, turma))).andExpect(status().isCreated());
	}

	@Test
	void cadastraAlunoAtivoESemResponsaveis() throws Exception {
		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": " C-001 ", "nome": " Maria Souza ", "idTurma": "C-T1" }
				"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.idDoAluno").value("C-001"))
			.andExpect(jsonPath("$.nome").value("Maria Souza"))
			.andExpect(jsonPath("$.turma.idTurma").value("C-T1"))
			.andExpect(jsonPath("$.quantidadeResponsaveis").value(0))
			.andExpect(jsonPath("$.ativo").value(true));

		mvc.perform(get("/api/alunos/C-001")).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Maria Souza"));
	}

	@Test
	void matriculaRepetidaRetorna409() throws Exception {
		cadastra("C-002", "Ana", "C-T1");

		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": "C-002", "nome": "Outra", "idTurma": "C-T1" }
				""")).andExpect(status().isConflict());
	}

	@Test
	void turmaInexistenteRetorna404() throws Exception {
		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": "C-003", "nome": "Ana", "idTurma": "NAO-EXISTE" }
				""")).andExpect(status().isNotFound());
	}

	@Test
	void camposObrigatoriosEMaximosSaoValidados() throws Exception {
		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": "", "nome": "", "idTurma": "" }
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.idDoAluno").exists())
			.andExpect(jsonPath("$.erros.nome").exists())
			.andExpect(jsonPath("$.erros.idTurma").exists());

		mvc.perform(post("/api/alunos").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idDoAluno": "12345678901234567", "nome": "Ana", "idTurma": "C-T1" }
				""")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros.idDoAluno").exists());
	}

	@Test
	void editaNomeETurmaMasNaoAMatricula() throws Exception {
		cadastra("C-004", "Ana", "C-T1");

		mvc.perform(put("/api/alunos/C-004").contentType(MediaType.APPLICATION_JSON).content("""
				{ "nome": "Ana Paula", "idTurma": "C-T2" }
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.idDoAluno").value("C-004"))
			.andExpect(jsonPath("$.nome").value("Ana Paula"))
			.andExpect(jsonPath("$.turma.idTurma").value("C-T2"));

		mvc.perform(put("/api/alunos/NAO-EXISTE").contentType(MediaType.APPLICATION_JSON).content("""
				{ "nome": "X", "idTurma": "C-T2" }
				""")).andExpect(status().isNotFound());
	}

	@Test
	void inativarMantemOAlunoMasTiraDasFilas() throws Exception {
		cadastra("C-005", "Beto", "C-T1");
		pendenciaService.registrar(List.of(new DadosDaPendencia(alunos.findById("C-005").orElseThrow(), 4,
				new BigDecimal("70.00"))));
		assertThat(pendencias.findByAlunoIdDoAluno("C-005")).isPresent();

		mvc.perform(post("/api/alunos/C-005/inativar"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.ativo").value(false));

		assertThat(pendencias.findByAlunoIdDoAluno("C-005")).isEmpty();
		// Continua na listagem, só marcado como inativo.
		mvc.perform(get("/api/alunos/C-005")).andExpect(jsonPath("$.ativo").value(false));

		mvc.perform(post("/api/alunos/C-005/reativar"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.ativo").value(true));
	}

	@Test
	void inativarAlunoInexistenteRetorna404() throws Exception {
		mvc.perform(post("/api/alunos/NAO-EXISTE/inativar")).andExpect(status().isNotFound());
		mvc.perform(post("/api/alunos/NAO-EXISTE/reativar")).andExpect(status().isNotFound());
	}

}
