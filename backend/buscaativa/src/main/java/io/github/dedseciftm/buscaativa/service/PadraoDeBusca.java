package io.github.dedseciftm.buscaativa.service;

/** Monta o padrão do LIKE para buscas por trecho de texto. */
final class PadraoDeBusca {

	private PadraoDeBusca() {
	}

	/** Vazio quando não há busca; senão o trecho em minúsculas, com {@code \}, {@code %} e {@code _} escapados. */
	static String de(String busca) {
		if (busca == null || busca.isBlank()) {
			return "";
		}
		var texto = busca.trim().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
		return "%" + texto + "%";
	}

}
