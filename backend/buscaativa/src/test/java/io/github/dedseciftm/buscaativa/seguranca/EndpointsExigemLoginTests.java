package io.github.dedseciftm.buscaativa.seguranca;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Todos os recursos da API (menos login) exigem token: sem ele, 401 em qualquer método. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithAnonymousUser
class EndpointsExigemLoginTests {

	private static final String ID = UUID.randomUUID().toString();

	@Autowired
	private MockMvc mvc;

	static Stream<Arguments> endpoints() {
		return Stream.of(
				Arguments.of(HttpMethod.GET, "/api/alunos"),
				Arguments.of(HttpMethod.GET, "/api/turmas"),
				Arguments.of(HttpMethod.POST, "/api/turmas"),
				Arguments.of(HttpMethod.GET, "/api/responsaveis"),
				Arguments.of(HttpMethod.DELETE, "/api/responsaveis/" + ID),
				Arguments.of(HttpMethod.GET, "/api/regras"),
				Arguments.of(HttpMethod.POST, "/api/regras"),
				Arguments.of(HttpMethod.PUT, "/api/regras/" + ID),
				Arguments.of(HttpMethod.PATCH, "/api/regras/" + ID + "/ativa"),
				Arguments.of(HttpMethod.DELETE, "/api/regras/" + ID),
				Arguments.of(HttpMethod.GET, "/api/mensagens"),
				Arguments.of(HttpMethod.POST, "/api/mensagens"),
				Arguments.of(HttpMethod.PATCH, "/api/mensagens/" + ID + "/status"),
				Arguments.of(HttpMethod.GET, "/api/modelos-mensagem"),
				Arguments.of(HttpMethod.POST, "/api/modelos-mensagem"),
				Arguments.of(HttpMethod.PUT, "/api/modelos-mensagem/" + ID),
				Arguments.of(HttpMethod.PATCH, "/api/modelos-mensagem/" + ID + "/ativo"),
				Arguments.of(HttpMethod.GET, "/api/pendencias"),
				Arguments.of(HttpMethod.GET, "/api/pendencias/resumo"),
				Arguments.of(HttpMethod.DELETE, "/api/pendencias/" + ID));
	}

	@ParameterizedTest(name = "{0} {1}")
	@MethodSource("endpoints")
	void semTokenRetorna401(HttpMethod metodo, String url) throws Exception {
		MockHttpServletRequestBuilder requisicao = switch (metodo.name()) {
			case "GET" -> get(url);
			case "POST" -> post(url);
			case "PUT" -> put(url);
			case "PATCH" -> patch(url);
			default -> delete(url);
		};
		mvc.perform(requisicao.contentType(MediaType.APPLICATION_JSON).content("{}"))
			.andExpect(status().isUnauthorized());
	}

}
