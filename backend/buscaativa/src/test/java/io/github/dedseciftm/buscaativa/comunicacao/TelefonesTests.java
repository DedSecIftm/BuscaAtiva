package io.github.dedseciftm.buscaativa.comunicacao;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import io.github.dedseciftm.buscaativa.comunicacao.Telefones;

class TelefonesTests {

	@ParameterizedTest
	@CsvSource(delimiter = '|', value = { "(34) 99999-1234|5534999991234", "34999991234|5534999991234",
			"+55 34 99999-1234|5534999991234", "034 3333-4444|553433334444", "5534999991234|5534999991234" })
	void normalizaParaOFormatoInternacional(String entrada, String esperado) {
		assertThat(Telefones.normalizar(entrada)).contains(esperado);
	}

	@Test
	void recusaNumerosQueNaoSaoBrasileirosValidos() {
		assertThat(Telefones.normalizar(null)).isEmpty();
		assertThat(Telefones.normalizar("")).isEmpty();
		assertThat(Telefones.normalizar("12345")).isEmpty();
		assertThat(Telefones.normalizar("+1 415 555 2671")).isEmpty();
	}

}
