package io.github.dedseciftm.buscaativa.comunicacao;

import java.util.Optional;

/** Regras de telefone do negócio: o cadastro guarda o número como o responsável informou; o envio exige só dígitos. */
public final class Telefones {

	private Telefones() {
	}

	/**
	 * Converte para o formato internacional, só com dígitos e código do país (55 para o Brasil). Aceita pontuação e o
	 * zero de operadora; devolve vazio se o número não tem o tamanho de um telefone brasileiro (com DDD).
	 */
	public static Optional<String> normalizar(String telefone) {
		if (telefone == null) {
			return Optional.empty();
		}
		// Tira a pontuação e o zero de operadora (034...). Número com DDD e sem país ganha o 55.
		var digitos = telefone.replaceAll("\\D", "").replaceFirst("^0+", "");
		if (digitos.length() == 10 || digitos.length() == 11) {
			digitos = "55" + digitos;
		}
		// 55 + DDD (11 a 99) + celular (9 e mais 8 dígitos) ou fixo (2 a 8 e mais 7 dígitos).
		boolean valido = digitos.matches("55[1-9][1-9](9\\d{8}|[2-8]\\d{7})");
		return valido ? Optional.of(digitos) : Optional.empty();
	}

}
