package io.github.dedseciftm.buscaativa.importacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Monta o POST de importação com um período válido, para os testes que não tratam do período. */
final class RequisicoesDeImportacao {

	static final String INICIO = "2025-03-01";
	static final String FIM = "2025-03-31";

	private RequisicoesDeImportacao() {
	}

	static MockMultipartHttpServletRequestBuilder importacao(MockMultipartFile arquivo) {
		return (MockMultipartHttpServletRequestBuilder) multipart("/api/importacoes").file(arquivo)
			.param("inicio", INICIO)
			.param("fim", FIM);
	}

}
