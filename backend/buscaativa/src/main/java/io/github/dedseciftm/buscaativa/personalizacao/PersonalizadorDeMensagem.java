package io.github.dedseciftm.buscaativa.personalizacao;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Troca as variáveis {@code {{nome}}} de um modelo pelos dados do aluno. */
public final class PersonalizadorDeMensagem {

	private static final Pattern VARIAVEL = Pattern.compile("\\{\\{\\s*([^{}\\s]*)\\s*}}");

	private PersonalizadorDeMensagem() {
	}

	/** Nomes usados no texto que não são variáveis conhecidas (na ordem em que aparecem, sem repetir). */
	public static Set<String> variaveisDesconhecidas(String texto) {
		Set<String> desconhecidas = new LinkedHashSet<>();
		var m = VARIAVEL.matcher(texto);
		while (m.find()) {
			if (VariavelDeMensagem.porNome(m.group(1)).isEmpty()) {
				desconhecidas.add(m.group(1));
			}
		}
		return desconhecidas;
	}

	/** Variáveis conhecidas usadas no texto. */
	public static Set<VariavelDeMensagem> variaveisUsadas(String texto) {
		Set<VariavelDeMensagem> usadas = new LinkedHashSet<>();
		var m = VARIAVEL.matcher(texto);
		while (m.find()) {
			VariavelDeMensagem.porNome(m.group(1)).ifPresent(usadas::add);
		}
		return usadas;
	}

	/**
	 * Preenche o texto. Chamar só depois de conferir que as fontes necessárias existem e que não há variáveis
	 * desconhecidas; o que sobrar sem valor fica como está.
	 */
	public static String personalizar(String texto, DadosDaMensagem dados) {
		return VARIAVEL.matcher(texto).replaceAll(m -> {
			var variavel = VariavelDeMensagem.porNome(m.group(1));
			return Matcher.quoteReplacement(variavel.isPresent() ? variavel.get().valorEm(dados) : m.group());
		});
	}

}
