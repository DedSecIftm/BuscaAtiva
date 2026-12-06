package io.github.dedseciftm.buscaativa.comunicacao;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Para desenvolvimento e demonstração: não envia nada, só registra no log e responde que deu certo. */
public class ServicoSimulado implements ServicoComunicacao {

	private static final Logger log = LoggerFactory.getLogger(ServicoSimulado.class);

	@Override
	public String nome() {
		return "simulado";
	}

	@Override
	public ResultadoDoEnvio enviar(MensagemParaEnvio mensagem) {
		log.info("[simulado] mensagem {} para {} ({} caracteres)", mensagem.referencia(), mensagem.telefone(),
				mensagem.texto().length());
		return ResultadoDoEnvio.enviada("simulado-" + UUID.randomUUID());
	}

	@Override
	public EstadoDaConexao verificarConexao() {
		return EstadoDaConexao.conectado();
	}

}
