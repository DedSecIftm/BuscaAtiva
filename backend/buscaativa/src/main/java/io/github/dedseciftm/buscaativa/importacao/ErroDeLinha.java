package io.github.dedseciftm.buscaativa.importacao;

import io.github.dedseciftm.buscaativa.model.ErroDaImportacao;
import io.github.dedseciftm.buscaativa.model.TipoDeErro;

/** Linha da planilha que ficou fora da importação, com o motivo. */
public record ErroDeLinha(int linha, TipoDeErro tipo, String mensagem) {

	public static ErroDeLinha de(ErroDaImportacao erro) {
		return new ErroDeLinha(erro.getNumeroDaLinha(), erro.getTipo(), erro.getMensagem());
	}

}
