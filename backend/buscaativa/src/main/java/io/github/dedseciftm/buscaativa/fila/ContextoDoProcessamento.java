package io.github.dedseciftm.buscaativa.fila;

import java.math.BigDecimal;
import java.util.List;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Responsavel;

/**
 * O que uma {@link EtapaDeProcessamento} recebe para trabalhar. Faltas e percentual são os da última importação, para
 * a mensagem refletir o dia da planilha. O aluno vem com a turma carregada; não navegue por outras associações.
 */
public record ContextoDoProcessamento(Aluno aluno, List<Responsavel> responsaveis, int faltas,
		BigDecimal percentualPresenca) {
}
