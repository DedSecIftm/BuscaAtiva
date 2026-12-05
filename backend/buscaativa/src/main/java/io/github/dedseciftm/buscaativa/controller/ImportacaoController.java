package io.github.dedseciftm.buscaativa.controller;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.importacao.ImportacaoInvalidaException;
import io.github.dedseciftm.buscaativa.importacao.ImportacaoService;
import io.github.dedseciftm.buscaativa.importacao.PlanilhaInvalidaException;
import io.github.dedseciftm.buscaativa.importacao.ResultadoDaImportacao;
import io.github.dedseciftm.buscaativa.importacao.ResumoDaImportacao;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/importacoes")
public class ImportacaoController {

	private final ImportacaoService service;

	public ImportacaoController(ImportacaoService service) {
		this.service = service;
	}

	/**
	 * Recebe o .xlsx no campo {@code arquivo} e o período da frequência em {@code inicio} e {@code fim}
	 * (AAAA-MM-DD). Cria ou atualiza turmas e alunos, grava as frequências e devolve o relatório da importação.
	 */
	@PostMapping(consumes = "multipart/form-data")
	public ResultadoDaImportacao importar(@RequestParam("arquivo") MultipartFile arquivo,
			@RequestParam(required = false) String inicio, @RequestParam(required = false) String fim,
			Authentication autenticacao) throws IOException {

		var nome = arquivo.getOriginalFilename();

		if (arquivo.isEmpty() || nome == null || !nome.toLowerCase().endsWith(".xlsx")) {
			throw new PlanilhaInvalidaException("Envie um arquivo .xlsx.");
		}

		try (var conteudo = arquivo.getInputStream()) {
			return service.importar(conteudo, nome, data(inicio, "início"), data(fim, "fim"),
					autenticacao == null ? null : autenticacao.getName());
		}
	}

	/** Histórico das importações, da mais recente para a mais antiga. */
	@GetMapping
	public List<ResumoDaImportacao> listar() {
		return service.listar();
	}

	/** Relatório completo de uma importação, com os erros e os alunos novos ou sem responsável. */
	@GetMapping("/{id}")
	public ResultadoDaImportacao buscar(@PathVariable UUID id) {
		return service.buscar(id);
	}

	// Recebe como texto para responder em português; com LocalDate direto, o Spring devolveria a mensagem padrão.
	private static LocalDate data(String texto, String campo) {
		if (texto == null || texto.isBlank()) {
			return null;
		}
		try {
			return LocalDate.parse(texto.trim());
		}
		catch (DateTimeParseException e) {
			throw new ImportacaoInvalidaException(
					"Data de " + campo + " do período inválida: use o formato AAAA-MM-DD.");
		}
	}

}
