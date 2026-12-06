package io.github.dedseciftm.buscaativa.envio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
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
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(roles = "USER")
@Transactional
class EnvioControllerTests {

	private static final String URL = "/api/envio";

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
	@Autowired
	private io.github.dedseciftm.buscaativa.fila.PendenciaRepository pendencias;

	private Importacao importacao;
	private RegraIrregularidade regra3;
	private RegraIrregularidade regra9;
	private ModeloMensagem modelo;

	@BeforeEach
	void preparaDados() {
		mensagens.deleteAll();
		modelos.deleteAll();
		regras.deleteAll();
		var turma = turmas.save(new Turma("E-TURMA", 2026, NivelEscolar.MEDIO, "REG 1", Periodo.MANHA));
		importacao = importacoes.save(new Importacao(Instant.now().plusSeconds(3600), LocalDate.of(2026, 3, 2),
				LocalDate.of(2026, 3, 13), "e.xlsx", "admin"));
		regra3 = regras.save(new RegraIrregularidade("Pelo menos 3", TipoRegra.SEGUIDAS, 3, null));
		regra9 = regras.save(new RegraIrregularidade("Pelo menos 9", TipoRegra.NO_PERIODO, 9, 30));
		modelo = modelos.save(new ModeloMensagem("Aviso", "{{nomeResponsavel}}, {{primeiroNomeAluno}} faltou {{faltas}} vezes.",
				regra3));

		aluno(turma, "E-A", "Ana Lima", 10, true, true);
		aluno(turma, "E-B", "Bruno Dias", 2, true, true);
		aluno(turma, "E-C", "Carla Melo", 8, false, true);
		aluno(turma, "E-D", "Davi Reis", 20, true, false);
	}

	private void aluno(Turma turma, String id, String nome, int faltas, boolean comResponsavel, boolean ativo) {
		var novo = new Aluno(id, turma, nome);
		novo.setAtivo(ativo);
		var aluno = alunos.save(novo);
		frequencias.save(new FrequenciaImportada(importacao, aluno, 2, new BigDecimal("80.00"), faltas, false));
		pendencias.save(new io.github.dedseciftm.buscaativa.fila.Pendencia(aluno, faltas, new BigDecimal("80.00"),
				comResponsavel ? io.github.dedseciftm.buscaativa.fila.StatusDaPendencia.NA_FILA_DE_ENVIO
						: io.github.dedseciftm.buscaativa.fila.StatusDaPendencia.AGUARDANDO_RESPONSAVEL));
		if (comResponsavel) {
			responsaveis.save(new Responsavel(aluno, "Resp " + nome.split(" ")[0], "Mãe", "34999991234", null));
		}
	}

	@Test
	void listaOsIrregularesComRegrasEResponsaveis() throws Exception {
		mvc.perform(get(URL + "/irregulares").param("idImportacao", importacao.getId().toString()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.importacao.id").value(importacao.getId().toString()))
			.andExpect(jsonPath("$.importacao.periodoInicio").value("2026-03-02"))
			// B (2 faltas) não é irregular e D (inativo) não entra.
			.andExpect(jsonPath("$.alunos", hasSize(2)))
			.andExpect(jsonPath("$.alunos[0].idDoAluno").value("E-A"))
			.andExpect(jsonPath("$.alunos[0].faltas").value(10))
			.andExpect(jsonPath("$.alunos[0].regras", hasSize(2)))
			.andExpect(jsonPath("$.alunos[0].quantidadeResponsaveis").value(1))
			.andExpect(jsonPath("$.alunos[1].idDoAluno").value("E-C"))
			.andExpect(jsonPath("$.alunos[1].regras", hasSize(1)))
			.andExpect(jsonPath("$.alunos[1].regras[0].nome").value("Pelo menos 3"))
			.andExpect(jsonPath("$.alunos[1].quantidadeResponsaveis").value(0));
	}

	@Test
	void quemJaFoiProcessadoOuRetiradoDaFilaSaiDaListaDePrepararEnvio() throws Exception {
		var ana = pendencias.findByAlunoIdDoAluno("E-A").orElseThrow();
		ana.concluir();
		pendencias.saveAndFlush(ana);

		mvc.perform(get(URL + "/irregulares").param("idImportacao", importacao.getId().toString()))
			.andExpect(jsonPath("$.alunos", hasSize(1)))
			.andExpect(jsonPath("$.alunos[0].idDoAluno").value("E-C"));
	}

	@Test
	void alunoRetiradoDaFilaSaiDaListaDePrepararEnvio() throws Exception {
		pendencias.delete(pendencias.findByAlunoIdDoAluno("E-A").orElseThrow());
		pendencias.flush();

		mvc.perform(get(URL + "/irregulares").param("idImportacao", importacao.getId().toString()))
			.andExpect(jsonPath("$.alunos", hasSize(1)))
			.andExpect(jsonPath("$.alunos[0].idDoAluno").value("E-C"));
	}

	@Test
	void semNenhumaRegraAtivaTodosOsAlunosDaFilaEntram() throws Exception {
		regra3.setAtiva(false);
		regra9.setAtiva(false);
		regras.saveAllAndFlush(java.util.List.of(regra3, regra9));

		// E-D é inativo e não entra; B (2 faltas) entra mesmo sem se enquadrar em regra alguma.
		mvc.perform(get(URL + "/irregulares").param("idImportacao", importacao.getId().toString()))
			.andExpect(jsonPath("$.alunos", hasSize(3)))
			.andExpect(jsonPath("$.alunos[?(@.idDoAluno=='E-B')].regras[0]", hasSize(0)));
	}

	@Test
	void regraDesativadaNaoIdentificaAlunos() throws Exception {
		regra3.setAtiva(false);
		regras.saveAndFlush(regra3);

		mvc.perform(get(URL + "/irregulares").param("idImportacao", importacao.getId().toString()))
			.andExpect(jsonPath("$.alunos", hasSize(1)))
			.andExpect(jsonPath("$.alunos[0].idDoAluno").value("E-A"))
			.andExpect(jsonPath("$.alunos[0].regras", hasSize(1)))
			.andExpect(jsonPath("$.alunos[0].regras[0].nome").value("Pelo menos 9"));
	}

	@Test
	void semImportacaoUsaAMaisRecenteEImportacaoInexistenteRetorna404() throws Exception {
		mvc.perform(get(URL + "/irregulares"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.importacao.id").value(importacao.getId().toString()))
			.andExpect(jsonPath("$.alunos", hasSize(2)));
		mvc.perform(get(URL + "/irregulares").param("idImportacao", UUID.randomUUID().toString()))
			.andExpect(status().isNotFound());
	}

	@Test
	void previaPreencheParaQuemTemResponsavelEExplicaOsDemais() throws Exception {
		mvc.perform(post(URL + "/previas").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "idsDosAlunos": ["E-A", "E-C", "E-A", "NAO-EXISTE"] }
				""".formatted(modelo.getId())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(3)))
			.andExpect(jsonPath("$[0].conteudo").value("Resp Ana, Ana faltou 10 vezes."))
			.andExpect(jsonPath("$[0].semResponsavel").value(false))
			.andExpect(jsonPath("$[1].conteudo").value(nullValue()))
			.andExpect(jsonPath("$[1].semResponsavel").value(true))
			.andExpect(jsonPath("$[1].motivo").value(containsString("responsável")))
			.andExpect(jsonPath("$[2].motivo").value("Aluno não encontrado."));
		assertThat(mensagens.count()).isZero();
	}

	@Test
	void previaRelataFaltaDeDadosDoModeloSemQuebrarALista() throws Exception {
		var exigeFrequencia = modelos.save(new ModeloMensagem("Outro", "{{faltas}}", regra3));
		var turma = turmas.findById("E-TURMA").orElseThrow();
		var semFrequencia = alunos.save(new Aluno("E-E", turma, "Eva Sem Frequencia"));
		responsaveis.save(new Responsavel(semFrequencia, "Resp Eva", "Pai", "34999990000", null));

		mvc.perform(post(URL + "/previas").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "idsDosAlunos": ["E-E", "E-A"] }
				""".formatted(exigeFrequencia.getId())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].conteudo").value(nullValue()))
			.andExpect(jsonPath("$[0].semResponsavel").value(false))
			.andExpect(jsonPath("$[0].motivo").value(containsString("frequência")))
			.andExpect(jsonPath("$[1].conteudo").value("10"));
	}

	@Test
	void confirmaRegistrandoSoQuemTemResponsavelComOTextoRevisado() throws Exception {
		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "itens": [
				  { "idDoAluno": "E-A", "conteudo": "  Texto revisado pela coordenação.  " },
				  { "idDoAluno": "E-C", "conteudo": "Sem responsável" },
				  { "idDoAluno": "E-D", "conteudo": "Inativo" },
				  { "idDoAluno": "E-A", "conteudo": "Repetido" } ] }
				""".formatted(modelo.getId())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.criadas").value(1))
			.andExpect(jsonPath("$.idsDasMensagens", hasSize(1)))
			.andExpect(jsonPath("$.ignorados", hasSize(3)))
			.andExpect(jsonPath("$.ignorados[0].idDoAluno").value("E-C"))
			.andExpect(jsonPath("$.ignorados[1].motivo").value("Aluno inativo."));

		var criadas = mensagens.findAll();
		assertThat(criadas).hasSize(1);
		assertThat(criadas.get(0).getConteudo()).isEqualTo("Texto revisado pela coordenação.");
		assertThat(criadas.get(0).getStatus()).isEqualTo(StatusMensagem.PENDENTE);
		assertThat(criadas.get(0).getRegra().getId()).isEqualTo(regra3.getId());
		assertThat(criadas.get(0).getDestinatarioNome()).startsWith("Resp ");
		assertThat(criadas.get(0).getDestinatarioTelefone()).isEqualTo("34999991234");
	}

	@Test
	void andamentoContaPorStatusEListaOsProblemas() throws Exception {
		var ana = alunos.findById("E-A").orElseThrow();
		var enviada = new io.github.dedseciftm.buscaativa.model.Mensagem(ana, regra3, "Enviada");
		enviada.registrarEnvio("WA-1", Instant.now());
		var falhou = new io.github.dedseciftm.buscaativa.model.Mensagem(ana, regra3, "Falhou");
		falhou.registrarFalha("O número não tem WhatsApp.", true, 3, Instant.now());
		var parada = new io.github.dedseciftm.buscaativa.model.Mensagem(ana, regra3, "Parada");
		parada.registrarProblemaDeConfiguracao("WhatsApp desconectado.");
		var nova = new io.github.dedseciftm.buscaativa.model.Mensagem(ana, regra3, "Nova");
		mensagens.saveAll(java.util.List.of(enviada, falhou, parada, nova));

		mvc.perform(post(URL + "/andamento").contentType(MediaType.APPLICATION_JSON).content("""
				{ "ids": ["%s", "%s", "%s", "%s", "%s"] }
				""".formatted(enviada.getId(), falhou.getId(), parada.getId(), nova.getId(), UUID.randomUUID())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(4))
			.andExpect(jsonPath("$.pendentes").value(2))
			.andExpect(jsonPath("$.enviadas").value(1))
			.andExpect(jsonPath("$.falhas").value(1))
			.andExpect(jsonPath("$.concluido").value(false))
			.andExpect(jsonPath("$.idsPendentes", hasSize(2)))
			.andExpect(jsonPath("$.comProblema", hasSize(2)))
			.andExpect(jsonPath("$.comProblema[0].nomeDoAluno").value("Ana Lima"))
			.andExpect(jsonPath("$.comProblema[?(@.status=='FALHA')].erro").value("O número não tem WhatsApp."));

		mvc.perform(post(URL + "/andamento").contentType(MediaType.APPLICATION_JSON).content("{ \"ids\": [] }"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void confirmacaoRecusaModeloDesativadoEDadosInvalidos() throws Exception {
		modelo.setAtivo(false);
		modelos.saveAndFlush(modelo);

		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "itens": [ { "idDoAluno": "E-A", "conteudo": "Oi" } ] }
				""".formatted(modelo.getId())))
			.andExpect(status().isConflict());
		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "itens": [ { "idDoAluno": "E-A", "conteudo": "  " } ] }
				""".formatted(modelo.getId())))
			.andExpect(status().isBadRequest());
		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.idModelo").exists())
			.andExpect(jsonPath("$.erros.itens").exists());
		mvc.perform(post(URL + "/previas").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
		assertThat(mensagens.count()).isZero();
	}

	@Test
	void modeloOuAlunoInexistentesRetornam404() throws Exception {
		mvc.perform(post(URL + "/previas").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "idsDosAlunos": ["E-A"] }
				""".formatted(UUID.randomUUID())))
			.andExpect(status().isNotFound());
		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("""
				{ "idModelo": "%s", "itens": [ { "idDoAluno": "NAO-EXISTE", "conteudo": "Oi" } ] }
				""".formatted(modelo.getId())))
			.andExpect(status().isNotFound());
	}

	@Test
	@WithAnonymousUser
	void semLoginRetorna401() throws Exception {
		mvc.perform(get(URL + "/irregulares")).andExpect(status().isUnauthorized());
		mvc.perform(post(URL + "/previas").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
		mvc.perform(post(URL + "/confirmar").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
	}

}
