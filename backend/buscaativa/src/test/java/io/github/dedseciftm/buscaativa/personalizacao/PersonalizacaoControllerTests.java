package io.github.dedseciftm.buscaativa.personalizacao;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.FrequenciaImportada;
import io.github.dedseciftm.buscaativa.model.Importacao;
import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.Responsavel;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.FrequenciaImportadaRepository;
import io.github.dedseciftm.buscaativa.repository.ImportacaoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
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
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class PersonalizacaoControllerTests {

	private static final String URL = "/api/modelos-mensagem";
	private static final String ALUNO = "P-ALUNO-1";
	private static final String CORPO_ALUNO = "{ \"idDoAluno\": \"" + ALUNO + "\" }";

	@Autowired
	private MockMvc mvc;
	@Autowired
	private TurmaRepository turmas;
	@Autowired
	private AlunoRepository alunos;
	@Autowired
	private ResponsavelRepository responsaveis;
	@Autowired
	private ImportacaoRepository importacoes;
	@Autowired
	private FrequenciaImportadaRepository frequencias;
	@Autowired
	private RegraRepository regras;
	@Autowired
	private ModeloMensagemRepository modelos;
	@Autowired
	private MensagemRepository mensagens;

	private Aluno aluno;
	private RegraIrregularidade regra;

	@BeforeEach
	void preparaDados() {
		modelos.deleteAll();
		var turma = turmas.save(new Turma("P-TURMA-1", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		aluno = alunos.save(new Aluno(ALUNO, turma, "Maria da Silva"));
		regra = regras.save(new RegraIrregularidade("Faltas seguidas P", TipoRegra.SEGUIDAS, 3, null));
	}

	private void cadastraResponsavel() {
		responsaveis.save(new Responsavel(aluno, "Ana Silva", "Mãe", "34999991234", null));
	}

	private void cadastraFrequencia(Instant dataHora, int faltas, String presenca) {
		var importacao = importacoes.save(new Importacao(dataHora, LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 13),
				"a.xlsx", "admin"));
		frequencias.save(new FrequenciaImportada(importacao, aluno, 2, new BigDecimal(presenca), faltas, false));
	}

	private ModeloMensagem modelo(String conteudo) {
		return modelos.save(new ModeloMensagem("Aviso", conteudo, regra));
	}

	@Test
	void listaAsVariaveisDisponiveis() throws Exception {
		mvc.perform(get(URL + "/variaveis"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].uso").value(hasItem("{{nomeAluno}}")))
			.andExpect(jsonPath("$[*].nome").value(hasItem("percentualPresenca")));
	}

	@Test
	void modeloComVariavelDesconhecidaEhRecusado() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(
				"{ \"titulo\": \"T\", \"conteudo\": \"Oi {{idade}}\", \"idRegra\": \"" + regra.getId() + "\" }"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.variaveisValidas").exists());
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(
				"{ \"titulo\": \"T\", \"conteudo\": \"Oi {{nomeAluno}}\", \"idRegra\": \"" + regra.getId() + "\" }"))
			.andExpect(status().isCreated());
	}

	@Test
	void previaPreencheSemCriarMensagem() throws Exception {
		cadastraResponsavel();
		cadastraFrequencia(Instant.parse("2026-03-14T10:00:00Z"), 5, "90.00");
		var m = modelo("{{nomeResponsavel}}, {{primeiroNomeAluno}} tem {{faltas}} faltas ({{percentualPresenca}}%).");

		mvc.perform(post(URL + "/" + m.getId() + "/previa").contentType(MediaType.APPLICATION_JSON).content(CORPO_ALUNO))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.conteudo").value("Ana Silva, Maria tem 5 faltas (90%)."));
		assertThat(mensagens.count()).isZero();
	}

	@Test
	void geraMensagemPendenteComTextoPersonalizadoUsandoAFrequenciaMaisRecente() throws Exception {
		cadastraFrequencia(Instant.parse("2026-02-01T10:00:00Z"), 2, "95.00");
		cadastraFrequencia(Instant.parse("2026-03-14T10:00:00Z"), 8, "80.00");
		var m = modelo("{{nomeAluno}} faltou {{faltas}} vezes. Regra: {{nomeRegra}}.");

		mvc.perform(post(URL + "/" + m.getId() + "/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.conteudo").value("Maria da Silva faltou 8 vezes. Regra: Faltas seguidas P."))
			.andExpect(jsonPath("$.status").value("PENDENTE"))
			.andExpect(jsonPath("$.idRegra").value(regra.getId().toString()))
			.andExpect(jsonPath("$.idDoAluno").value(ALUNO));
		assertThat(mensagens.count()).isEqualTo(1);
	}

	@Test
	void semResponsavelOuSemFrequenciaRetorna409SoQuandoOModeloPrecisa() throws Exception {
		var precisaResponsavel = modelo("Olá {{nomeResponsavel}}");
		mvc.perform(post(URL + "/" + precisaResponsavel.getId() + "/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("responsável")));

		var precisaFrequencia = modelos.save(new ModeloMensagem("Outro", "{{faltas}} faltas", regra));
		mvc.perform(post(URL + "/" + precisaFrequencia.getId() + "/previa").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("frequência")));

		var semVariaveisDeFonte = modelos.save(new ModeloMensagem("Simples", "{{nomeAluno}} faltou", regra));
		mvc.perform(post(URL + "/" + semVariaveisDeFonte.getId() + "/previa").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isOk());
		assertThat(mensagens.count()).isZero();
	}

	@Test
	void modeloDesativadoNaoGeraMensagemMasPodeSerPrevisualizado() throws Exception {
		var m = modelo("{{nomeAluno}}");
		m.setAtivo(false);
		modelos.saveAndFlush(m);

		mvc.perform(post(URL + "/" + m.getId() + "/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isConflict());
		mvc.perform(post(URL + "/" + m.getId() + "/previa").contentType(MediaType.APPLICATION_JSON).content(CORPO_ALUNO))
			.andExpect(status().isOk());
	}

	@Test
	void recusaTextoPersonalizadoMaiorQueOLimite() throws Exception {
		var longo = new Aluno("P-ALUNO-2", aluno.getTurma(), "N".repeat(100));
		alunos.save(longo);
		var m = modelo("{{nomeAluno}}".repeat(10) + "x".repeat(950 - 120));

		mvc.perform(post(URL + "/" + m.getId() + "/previa").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"idDoAluno\": \"P-ALUNO-2\" }"))
			.andExpect(status().isConflict());
	}

	@Test
	void validaEntradaEReferencias() throws Exception {
		var m = modelo("{{nomeAluno}}");

		mvc.perform(post(URL + "/" + m.getId() + "/previa").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
		mvc.perform(post(URL + "/" + m.getId() + "/previa").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"idDoAluno\": \"INEXISTENTE\" }"))
			.andExpect(status().isNotFound());
		mvc.perform(post(URL + "/" + UUID.randomUUID() + "/mensagens").contentType(MediaType.APPLICATION_JSON)
				.content(CORPO_ALUNO))
			.andExpect(status().isNotFound());
	}

}
