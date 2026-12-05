package io.github.dedseciftm.buscaativa.mensagem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import io.github.dedseciftm.buscaativa.repository.TurmaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regras com mensagens ou modelos não podem ser apagadas (o histórico de envios depende delas), e a recusa deve ser
 * um 409 claro, não um erro de servidor. Sem {@code @Transactional}: a restrição do banco só dispara ao confirmar.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
class IntegridadeDasRegrasTests {

	@Autowired
	private MockMvc mvc;
	@Autowired
	private RegraRepository regras;
	@Autowired
	private ModeloMensagemRepository modelos;
	@Autowired
	private MensagemRepository mensagens;
	@Autowired
	private AlunoRepository alunos;
	@Autowired
	private TurmaRepository turmas;

	@Test
	void regraSemDependentesPodeSerExcluida() throws Exception {
		var regra = regras.save(new RegraIrregularidade("Integridade livre", TipoRegra.SEGUIDAS, 3, null));

		mvc.perform(delete("/api/regras/" + regra.getId())).andExpect(status().isNoContent());
		assertThat(regras.existsById(regra.getId())).isFalse();
	}

	@Test
	void regraComModeloNaoPodeSerExcluida() throws Exception {
		var regra = regras.save(new RegraIrregularidade("Integridade modelo", TipoRegra.SEGUIDAS, 3, null));
		var modelo = modelos.save(new ModeloMensagem("Aviso", "Oi", regra));
		try {
			mvc.perform(delete("/api/regras/" + regra.getId())).andExpect(status().isConflict());
			assertThat(regras.existsById(regra.getId())).isTrue();
		}
		finally {
			modelos.delete(modelo);
			regras.delete(regra);
		}
	}

	@Test
	void regraComMensagemNaoPodeSerExcluida() throws Exception {
		var regra = regras.save(new RegraIrregularidade("Integridade mensagem", TipoRegra.SEGUIDAS, 3, null));
		var turma = turmas.save(new Turma("INT-TURMA", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		var aluno = alunos.save(new Aluno("INT-ALUNO", turma, "Ana"));
		var mensagem = mensagens.save(new Mensagem(aluno, regra, "Oi"));
		try {
			mvc.perform(delete("/api/regras/" + regra.getId())).andExpect(status().isConflict());
			assertThat(mensagens.existsById(mensagem.getId())).isTrue();
		}
		finally {
			mensagens.delete(mensagem);
			regras.delete(regra);
			alunos.delete(aluno);
			turmas.delete(turma);
		}
	}

}
