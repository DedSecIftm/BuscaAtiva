package io.github.dedseciftm.buscaativa.dto;

import io.github.dedseciftm.buscaativa.personalizacao.VariavelDeMensagem;

public record VariavelResponse(String nome, String uso, String descricao) {

	public static VariavelResponse de(VariavelDeMensagem v) {
		return new VariavelResponse(v.nome(), "{{" + v.nome() + "}}", v.descricao());
	}

}
