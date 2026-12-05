package io.github.dedseciftm.buscaativa.controller;

import java.net.URI;
import java.util.List;

import io.github.dedseciftm.buscaativa.dto.AlunoAtualizacaoRequest;
import io.github.dedseciftm.buscaativa.dto.AlunoRequest;
import io.github.dedseciftm.buscaativa.dto.AlunoResponse;
import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.dto.ResponsavelRequest;
import io.github.dedseciftm.buscaativa.dto.ResponsavelResponse;
import io.github.dedseciftm.buscaativa.service.AlunoService;
import io.github.dedseciftm.buscaativa.service.ResponsavelService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Alunos (cadastro, edição, inativação) e os responsáveis de cada um. */
@RestController
@RequestMapping("/api/alunos")
public class AlunoController {

	private final AlunoService alunos;
	private final ResponsavelService responsaveis;

	public AlunoController(AlunoService alunos, ResponsavelService responsaveis) {
		this.alunos = alunos;
		this.responsaveis = responsaveis;
	}

	/**
	 * Alunos em páginas de 30 (até 100), por nome. Filtros opcionais: {@code idTurma}, {@code situacao}
	 * ({@code ativos}, {@code inativos} ou {@code todos}) e {@code busca} por nome ou matrícula.
	 */
	@GetMapping
	public Pagina<AlunoResponse> listar(@RequestParam(required = false) String idTurma,
			@RequestParam(required = false) String situacao, @RequestParam(required = false) String busca,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamanho) {
		return alunos.pesquisar(idTurma, situacao, busca, pagina, tamanho);
	}

	@GetMapping("/{id}")
	public AlunoResponse buscar(@PathVariable String id) {
		return alunos.buscar(id);
	}

	@GetMapping("/{id}/responsaveis")
	public List<ResponsavelResponse> listarResponsaveis(@PathVariable String id) {
		return responsaveis.listarDoAluno(id);
	}

	@PostMapping("/{id}/responsaveis")
	public ResponseEntity<ResponsavelResponse> cadastrarResponsavel(@PathVariable String id,
			@Valid @RequestBody ResponsavelRequest dados) {
		var criado = responsaveis.criar(id, dados);
		return ResponseEntity.created(URI.create("/api/responsaveis/" + criado.id())).body(criado);
	}

	@PostMapping
	public ResponseEntity<AlunoResponse> criar(@Valid @RequestBody AlunoRequest dados) {
		var criado = alunos.criar(dados);
		return ResponseEntity.created(URI.create("/api/alunos/" + criado.idDoAluno())).body(criado);
	}

	@PutMapping("/{id}")
	public AlunoResponse atualizar(@PathVariable String id, @Valid @RequestBody AlunoAtualizacaoRequest dados) {
		return alunos.atualizar(id, dados);
	}

	/** Não exclui: o aluno fica inativo, sai das filas e pode ser reativado. */
	@PostMapping("/{id}/inativar")
	public AlunoResponse inativar(@PathVariable String id) {
		return alunos.inativar(id);
	}

	@PostMapping("/{id}/reativar")
	public AlunoResponse reativar(@PathVariable String id) {
		return alunos.reativar(id);
	}

}
