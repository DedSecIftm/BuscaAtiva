package io.github.dedseciftm.buscaativa.comunicacao;

/**
 * O que o sistema pede a um provedor: um texto para um telefone. Não carrega nada do modelo de dados da escola, para que
 * os provedores não dependam dele.
 *
 * @param telefone somente dígitos, com código do país e DDD (por exemplo {@code 5534999990000})
 * @param texto conteúdo já personalizado
 * @param referencia identificador da mensagem no sistema, para logs e correlação no provedor
 */
public record MensagemParaEnvio(String telefone, String texto, String referencia) {
}
