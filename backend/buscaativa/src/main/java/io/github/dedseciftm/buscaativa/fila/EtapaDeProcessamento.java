package io.github.dedseciftm.buscaativa.fila;

/**
 * Uma etapa do que acontece com cada aluno da fila de processamento. É aqui que se escolhe o que fazer: mandar uma
 * mensagem no WhatsApp, enviar um e-mail, registrar uma ocorrência, etc.
 *
 * <p>
 * <b>Para criar uma etapa nova</b>, basta uma classe {@code @Component} que implemente esta interface. Não é preciso
 * alterar mais nada: o {@link ProcessadorDaFilaDeEnvio} descobre todas as etapas sozinho e as executa, para cada aluno,
 * na ordem do {@code @Order} (menor valor primeiro).
 *
 * <pre>{@code
 * @Component
 * @Order(10)
 * class EnvioPorWhatsApp implements EtapaDeProcessamento {
 *     public String nome() { return "whatsapp"; }
 *     public void executar(ContextoDoProcessamento c) {
 *         c.responsaveis().forEach(r -> whatsapp.enviar(r.getTelefone(), texto(c)));
 *     }
 * }
 *
 * @Component
 * @Order(20)
 * class EnvioPorEmail implements EtapaDeProcessamento { ... }
 * }</pre>
 *
 * <p>
 * <b>Falhas:</b> se {@link #executar} lançar uma exceção, o aluno vai para a fila de falhas com a mensagem do erro e as
 * etapas seguintes não rodam. Ao tentar de novo (pela tela), as etapas que já deram certo são puladas, então o
 * WhatsApp não é reenviado só porque o e-mail falhou. Mesmo assim, procure fazer cada etapa de modo que repetir seja
 * inofensivo.
 *
 * <p>
 * A etapa roda fora de qualquer transação do banco, então pode demorar (chamar uma API externa, por exemplo) sem
 * segurar conexão. O {@link ContextoDoProcessamento} já vem com os dados carregados.
 */
public interface EtapaDeProcessamento {

	/**
	 * Identificador estável e único da etapa (por exemplo {@code "whatsapp"}). É gravado para lembrar quais etapas já
	 * foram feitas em cada aluno, então não o altere depois de em uso. Não pode conter vírgula.
	 */
	String nome();

	/** Faz o trabalho da etapa para um aluno. Lance uma exceção para indicar que falhou. */
	void executar(ContextoDoProcessamento contexto) throws Exception;

}
