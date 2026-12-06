package io.github.dedseciftm.buscaativa.aluno;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** A listagem de alunos vem em páginas de 30 e aceita filtros feitos no banco. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class PaginacaoDeAlunosTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private TurmaRepository turmas;

	@Autowired
	private AlunoRepository alunos;

	@Autowired
	private ResponsavelRepository responsaveis;

	@BeforeEach
	void alunosDeTeste() {
		var turmaA = turmas.save(new Turma("PG-A", 1, NivelEscolar.MEDIO, "REG 1", null));
		var turmaB = turmas.save(new Turma("PG-B", 2, NivelEscolar.MEDIO, "REG 1", null));
		for (int i = 0; i < 65; i++) {
			var aluno = alunos.save(new Aluno(String.format("PGA%03d", i), turmaA, String.format("Aluno %03d", i)));
			if (i == 0) {
				responsaveis.save(new Responsavel(aluno, "Resp", "Mãe", "34999990000", null));
			}
		}
		var inativo = alunos.save(new Aluno("PGB-1", turmaB, "Beatriz Inativa"));
		inativo.setAtivo(false);
		alunos.save(new Aluno("PGB-2", turmaB, "Carlos 100% Ativo"));
		alunos.flush();
	}

	@Test
	void devolveTrintaPorPaginaPorPadrao() throws Exception {
		mvc.perform(get("/api/alunos").param("idTurma", "PG-A"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.itens", hasSize(30)))
			.andExpect(jsonPath("$.pagina").value(0))
			.andExpect(jsonPath("$.tamanho").value(30))
			.andExpect(jsonPath("$.total").value(65))
			.andExpect(jsonPath("$.totalDePaginas").value(3))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGA000"))
			.andExpect(jsonPath("$.itens[0].quantidadeResponsaveis").value(1));
	}

	@Test
	void ultimaPaginaTrazOQueSobrou() throws Exception {
		mvc.perform(get("/api/alunos").param("idTurma", "PG-A").param("pagina", "2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.itens", hasSize(5)))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGA060"))
			.andExpect(jsonPath("$.itens[0].quantidadeResponsaveis").value(0));
	}

	@Test
	void paginaAlemDoFimVemVazia() throws Exception {
		mvc.perform(get("/api/alunos").param("idTurma", "PG-A").param("pagina", "9"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.itens", hasSize(0)))
			.andExpect(jsonPath("$.total").value(65));
	}

	@Test
	void tamanhoEPaginaForaDoIntervaloSaoCorrigidos() throws Exception {
		mvc.perform(get("/api/alunos").param("idTurma", "PG-A").param("tamanho", "5000").param("pagina", "-3"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.tamanho").value(100))
			.andExpect(jsonPath("$.pagina").value(0))
			.andExpect(jsonPath("$.itens", hasSize(65)));
	}

	@Test
	void filtraPorSituacao() throws Exception {
		mvc.perform(get("/api/alunos").param("idTurma", "PG-B").param("situacao", "inativos"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGB-1"));
		mvc.perform(get("/api/alunos").param("idTurma", "PG-B").param("situacao", "ativos"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGB-2"));
		mvc.perform(get("/api/alunos").param("idTurma", "PG-B").param("situacao", "todos"))
			.andExpect(jsonPath("$.total").value(2));
	}

	@Test
	void buscaPorNomeOuMatriculaSemDiferenciarMaiusculas() throws Exception {
		mvc.perform(get("/api/alunos").param("busca", "beatriz"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGB-1"));
		mvc.perform(get("/api/alunos").param("busca", "pgb-2"))
			.andExpect(jsonPath("$.total").value(1));
	}

	@Test
	void caracteresCoringaDaBuscaValemComoTextoComum() throws Exception {
		mvc.perform(get("/api/alunos").param("busca", "100%"))
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.itens[0].idDoAluno").value("PGB-2"));
		mvc.perform(get("/api/alunos").param("busca", "%")).andExpect(jsonPath("$.total").value(1));
		mvc.perform(get("/api/alunos").param("busca", "_")).andExpect(jsonPath("$.total").value(0));
	}

}
