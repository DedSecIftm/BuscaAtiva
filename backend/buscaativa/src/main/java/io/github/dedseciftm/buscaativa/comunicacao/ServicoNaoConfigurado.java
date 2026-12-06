package io.github.dedseciftm.buscaativa.comunicacao;

import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.MotivoDaFalha;

/** Usado enquanto nenhum provedor está configurado: nada sai, e as mensagens continuam pendentes. */
public class ServicoNaoConfigurado implements ServicoComunicacao {

	static final String AVISO = "Nenhum provedor de comunicação está configurado (comunicacao.provedor).";

	@Override
	public String nome() {
		return "nenhum";
	}

	@Override
	public ResultadoDoEnvio enviar(MensagemParaEnvio mensagem) {
		return ResultadoDoEnvio.falha(MotivoDaFalha.NAO_CONFIGURADO, AVISO);
	}

	@Override
	public EstadoDaConexao verificarConexao() {
		return EstadoDaConexao.indisponivel(AVISO);
	}

}
