package io.github.dedseciftm.buscaativa.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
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
class ModeloMensagemControllerTests {

	private static final String URL = "/api/modelos-mensagem";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private RegraRepository regras;

	@Autowired
	private ModeloMensagemRepository modelos;

	private RegraIrregularidade regra;
	private RegraIrregularidade outraRegra;

	@BeforeEach
	void preparaRegras() {
		modelos.deleteAll();
		regra = regras.save(new RegraIrregularidade("Faltas seguidas MM", TipoRegra.SEGUIDAS, 3, null));
		outraRegra = regras.save(new RegraIrregularidade("Faltas no período MM", TipoRegra.NO_PERIODO, 4, 10));
	}

	private String corpo(String titulo, String conteudo, Object idRegra) {
		return "{ \"titulo\": \"%s\", \"conteudo\": \"%s\", \"idRegra\": \"%s\" }".formatted(titulo, conteudo, idRegra);
	}

	@Test
	void criaModeloAtivoAssociadoARegra() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("  Primeiro aviso ", "  Seu filho faltou.  ", regra.getId())))
			.andExpect(status().isCreated())
			.andExpect(header().exists("Location"))
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.titulo").value("Primeiro aviso"))
			.andExpect(jsonPath("$.conteudo").value("Seu filho faltou."))
			.andExpect(jsonPath("$.idRegra").value(regra.getId().toString()))
			.andExpect(jsonPath("$.nomeDaRegra").value("Faltas seguidas MM"))
			.andExpect(jsonPath("$.ativo").value(true))
			.andExpect(jsonPath("$.criadoEm").isNotEmpty());
		assertThat(modelos.count()).isEqualTo(1);
	}

	@Test
	void validaCamposEReferencias() throws Exception {
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.titulo").exists())
			.andExpect(jsonPath("$.erros.conteudo").exists())
			.andExpect(jsonPath("$.erros.idRegra").exists());
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("a".repeat(101), "b".repeat(1001), regra.getId())))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.erros.titulo").exists())
			.andExpect(jsonPath("$.erros.conteudo").exists());
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("   ", "Oi", regra.getId())))
			.andExpect(status().isBadRequest());
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("T", "Oi", UUID.randomUUID())))
			.andExpect(status().isNotFound());
	}

	@Test
	void recusaTituloDuplicadoNaMesmaRegraMasAceitaEmOutra() throws Exception {
		modelos.save(new ModeloMensagem("Aviso", "Oi", regra));

		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(corpo("aviso", "Outro", regra.getId())))
			.andExpect(status().isConflict());
		mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("Aviso", "Outro", outraRegra.getId())))
			.andExpect(status().isCreated());
	}

	@Test
	void editaModeloInclusiveARegraMantendoOTitulo() throws Exception {
		var modelo = modelos.save(new ModeloMensagem("Aviso", "Oi", regra));
		modelos.save(new ModeloMensagem("Aviso 2", "Oi", regra));

		mvc.perform(put(URL + "/" + modelo.getId()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("Aviso", "Novo texto", outraRegra.getId())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.conteudo").value("Novo texto"))
			.andExpect(jsonPath("$.idRegra").value(outraRegra.getId().toString()))
			.andExpect(jsonPath("$.ativo").value(true));
		mvc.perform(put(URL + "/" + modelo.getId()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("aviso 2", "X", regra.getId())))
			.andExpect(status().isConflict());
		mvc.perform(put(URL + "/" + modelo.getId()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("Aviso 3", "X", regra.getId())))
			.andExpect(status().isOk());
		mvc.perform(put(URL + "/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("A", "B", regra.getId())))
			.andExpect(status().isNotFound());
	}

	@Test
	void ativaEDesativaModelo() throws Exception {
		var modelo = modelos.save(new ModeloMensagem("Aviso", "Oi", regra));

		mvc.perform(patch(URL + "/" + modelo.getId() + "/ativo").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"ativo\": false }"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.ativo").value(false));
		assertThat(modelos.findById(modelo.getId()).orElseThrow().isAtivo()).isFalse();
		mvc.perform(patch(URL + "/" + modelo.getId() + "/ativo").contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isBadRequest());
		mvc.perform(patch(URL + "/" + UUID.randomUUID() + "/ativo").contentType(MediaType.APPLICATION_JSON)
				.content("{ \"ativo\": true }"))
			.andExpect(status().isNotFound());
	}

	@Test
	void consultaPorIdEFiltros() throws Exception {
		var a = modelos.save(new ModeloMensagem("A", "Oi", regra));
		var b = new ModeloMensagem("B", "Oi", regra);
		b.setAtivo(false);
		modelos.save(b);
		modelos.save(new ModeloMensagem("C", "Oi", outraRegra));

		mvc.perform(get(URL + "/" + a.getId())).andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("A"));
		mvc.perform(get(URL + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
		mvc.perform(get(URL)).andExpect(jsonPath("$", hasSize(3)));
		mvc.perform(get(URL).param("idRegra", regra.getId().toString())).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get(URL).param("ativo", "true")).andExpect(jsonPath("$", hasSize(2)));
		mvc.perform(get(URL).param("idRegra", regra.getId().toString()).param("ativo", "false"))
			.andExpect(jsonPath("$", hasSize(1)));
	}

	@Test
	@WithAnonymousUser
	void semLoginRetorna401() throws Exception {
		mvc.perform(get(URL)).andExpect(status().isUnauthorized());
	}

}
