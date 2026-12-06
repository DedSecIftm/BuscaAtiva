package io.github.dedseciftm.buscaativa.comunicacao;

/**
 * Porta de saída para qualquer canal que entregue mensagens aos responsáveis (WhatsApp, SMS, e-mail...). O sistema só
 * conhece esta interface: as regras de negócio (quem recebe, o que acontece com a mensagem depois do envio, quantas
 * tentativas) ficam em {@link EnvioDeMensagemService} e nunca dependem de um provedor específico.
 *
 * <p>
 * <b>Para criar um provedor novo</b>: implemente esta interface (um cliente HTTP, por exemplo), traga a configuração
 * dele para {@link ComunicacaoProperties} e registre-o em {@link ComunicacaoConfig#servicoDeComunicacao}, escolhendo-o
 * com {@code comunicacao.provedor}. Nenhuma outra parte do sistema muda.
 *
 * <p>
 * <b>Contrato:</b> as operações não lançam exceção para falhas esperadas (número inexistente, provedor fora do ar,
 * credencial recusada). Elas devolvem o resultado descrevendo o que houve, já classificado em
 * {@link ResultadoDoEnvio.MotivoDaFalha}, para o sistema decidir se tenta de novo ou desiste.
 */
public interface ServicoComunicacao {

	/** Nome curto do provedor, mostrado ao usuário e gravado nos registros (por exemplo {@code "evolution"}). */
	String nome();

	/** Envia uma mensagem de texto. Pode demorar (chamada de rede), então não deve ser chamado dentro de transação. */
	ResultadoDoEnvio enviar(MensagemParaEnvio mensagem);

	/** Consulta se o provedor está pronto para enviar (por exemplo, se o WhatsApp está conectado). */
	EstadoDaConexao verificarConexao();

}
