package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.AtivacaoModeloRequest;
import io.github.dedseciftm.buscaativa.dto.ModeloMensagemRequest;
import io.github.dedseciftm.buscaativa.dto.ModeloMensagemResponse;
import io.github.dedseciftm.buscaativa.service.ModeloMensagemService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/modelos-mensagem")
public class ModeloMensagemController {

	private final ModeloMensagemService service;

	public ModeloMensagemController(ModeloMensagemService service) {
		this.service = service;
	}

	@GetMapping
	public List<ModeloMensagemResponse> listar(@RequestParam(required = false) UUID idRegra,
			@RequestParam(required = false) Boolean ativo) {
		return service.listar(idRegra, ativo);
	}

	@GetMapping("/{id}")
	public ModeloMensagemResponse buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}

	@PostMapping
	public ResponseEntity<ModeloMensagemResponse> criar(@Valid @RequestBody ModeloMensagemRequest dados) {
		var criado = service.criar(dados);
		return ResponseEntity.created(URI.create("/api/modelos-mensagem/" + criado.id())).body(criado);
	}

	@PutMapping("/{id}")
	public ModeloMensagemResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ModeloMensagemRequest dados) {
		return service.atualizar(id, dados);
	}

	@PatchMapping("/{id}/ativo")
	public ModeloMensagemResponse definirAtivo(@PathVariable UUID id, @Valid @RequestBody AtivacaoModeloRequest dados) {
		return service.definirAtivo(id, dados.ativo());
	}

}
