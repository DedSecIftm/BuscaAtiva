package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.util.List;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.comunicacao.EnvioDeMensagemService;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio;
import io.github.dedseciftm.buscaativa.dto.MensagemRequest;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.dto.MensagemStatusRequest;
import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.service.MensagemService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mensagens")
public class MensagemController {

	private final MensagemService service;
	private final EnvioDeMensagemService envio;

	public MensagemController(MensagemService service, EnvioDeMensagemService envio) {
		this.service = service;
		this.envio = envio;
	}

	/**
	 * Mensagens em páginas de 30 (até 100), da mais recente para a mais antiga. Filtros opcionais: {@code idAluno}
	 * (matrícula), {@code busca} (trecho do nome ou da matrícula), {@code idRegra}, {@code status} e o período de criação
	 * {@code de} e {@code ate} (AAAA-MM-DD, ambos inclusive).
	 */
	@GetMapping
	public Pagina<MensagemResponse> listar(@RequestParam(required = false) String idAluno,
			@RequestParam(required = false) String busca, @RequestParam(required = false) UUID idRegra,
			@RequestParam(required = false) StatusMensagem status,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamanho) {
		return service.listar(idAluno, busca, idRegra, status, de, ate, pagina, tamanho);
	}

	/** Quantas mensagens há em cada situação, para os contadores da tela de mensagens. */
	@GetMapping("/resumo")
	public Map<StatusMensagem, Long> resumo() {
		return service.resumo();
	}

	@GetMapping("/{id}")
	public MensagemResponse buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}

	@PostMapping
	public ResponseEntity<MensagemResponse> criar(@Valid @RequestBody MensagemRequest dados) {
		var criada = service.criar(dados);
		return ResponseEntity.created(URI.create("/api/mensagens/" + criada.id())).body(criada);
	}

	/**
	 * Tenta enviar agora uma mensagem pendente (por exemplo, para repetir uma que ficou parada). Devolve a mensagem como
	 * ficou; se o envio não é possível por falta de configuração do provedor, responde 409 com o motivo.
	 */
	@PostMapping("/{id}/enviar")
	public MensagemResponse enviar(@PathVariable UUID id) {
		var tentativa = envio.enviar(id);
		if (tentativa.resultado() instanceof ResultadoDoEnvio.NaoEnviada falha
				&& falha.motivo().natureza() == ResultadoDoEnvio.Natureza.CONFIGURACAO) {
			throw new ErrorResponseException(HttpStatus.CONFLICT,
					ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, falha.detalhe()), null);
		}
		return tentativa.mensagem();
	}

	@PatchMapping("/{id}/status")
	public MensagemResponse mudarStatus(@PathVariable UUID id, @Valid @RequestBody MensagemStatusRequest dados) {
		return service.mudarStatus(id, dados.status());
	}

}
