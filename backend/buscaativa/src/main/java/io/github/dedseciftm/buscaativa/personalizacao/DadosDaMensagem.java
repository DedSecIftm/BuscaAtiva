package io.github.dedseciftm.buscaativa.personalizacao;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.FrequenciaImportada;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.Responsavel;

/** Dados usados para preencher as variáveis; {@code responsavel} e {@code frequencia} podem não existir. */
public record DadosDaMensagem(Aluno aluno, Responsavel responsavel, FrequenciaImportada frequencia,
		RegraIrregularidade regra) {
}
