package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.util.List;

import io.github.dedseciftm.buscaativa.dto.TurmaAtualizacaoRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaRequest;
import io.github.dedseciftm.buscaativa.dto.TurmaResponse;
import io.github.dedseciftm.buscaativa.service.TurmaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Edição e exclusão só para ADMIN (ver SecurityConfiguration). */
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

	@GetMapping("/{id}")
	public TurmaResponse buscar(@PathVariable String id) {
		return service.buscar(id);
	}

	@PostMapping
	public ResponseEntity<TurmaResponse> criar(@Valid @RequestBody TurmaRequest dados) {
		var criada = service.criar(dados);
		return ResponseEntity.created(URI.create("/api/turmas/" + criada.idTurma())).body(criada);
	}

	@PutMapping("/{id}")
	public TurmaResponse atualizar(@PathVariable String id, @Valid @RequestBody TurmaAtualizacaoRequest dados) {
		return service.atualizar(id, dados);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> excluir(@PathVariable String id) {
		service.excluir(id);
		return ResponseEntity.noContent().build();
	}

}
