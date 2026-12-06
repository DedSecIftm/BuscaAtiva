package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.MensagemRequest;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.dto.MensagemStatusRequest;
import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.service.MensagemService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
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

	public MensagemController(MensagemService service) {
		this.service = service;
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

	@GetMapping("/{id}")
	public MensagemResponse buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}

	@PostMapping
	public ResponseEntity<MensagemResponse> criar(@Valid @RequestBody MensagemRequest dados) {
		var criada = service.criar(dados);
		return ResponseEntity.created(URI.create("/api/mensagens/" + criada.id())).body(criada);
	}

	@PatchMapping("/{id}/status")
	public MensagemResponse mudarStatus(@PathVariable UUID id, @Valid @RequestBody MensagemStatusRequest dados) {
		return service.mudarStatus(id, dados.status());
	}

}
