package io.github.dedseciftm.buscaativa.comunicacao;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Informa qual provedor de comunicação está em uso e se ele está pronto para enviar. */
@RestController
@RequestMapping("/api/comunicacao")
public class ComunicacaoController {

	public record StatusDaComunicacao(String provedor, EstadoDaConexao.Situacao situacao, String detalhe) {
	}

	private final ServicoComunicacao comunicacao;

	public ComunicacaoController(ServicoComunicacao comunicacao) {
		this.comunicacao = comunicacao;
	}

	@GetMapping("/status")
	public StatusDaComunicacao status() {
		var estado = comunicacao.verificarConexao();
		return new StatusDaComunicacao(comunicacao.nome(), estado.situacao(), estado.detalhe());
	}

}
