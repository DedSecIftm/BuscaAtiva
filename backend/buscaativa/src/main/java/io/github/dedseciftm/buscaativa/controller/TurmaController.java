package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.util.List;

import io.github.dedseciftm.buscaativa.dto.TurmaRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaResponse;
import io.github.dedseciftm.buscaativa.service.TurmaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/turmas")
public class TurmaController {

	private final TurmaService service;

	public TurmaController(TurmaService service) {
		this.service = service;
	}

	@GetMapping
	public List<TurmaResponse> listar() {
		return service.listar();
	}

	@PostMapping
	public ResponseEntity<TurmaResponse> criar(@Valid @RequestBody TurmaRequest dados) {
		var criada = service.criar(dados);
		return ResponseEntity.created(URI.create("/api/turmas/" + criada.idTurma())).body(criada);
	}

}
