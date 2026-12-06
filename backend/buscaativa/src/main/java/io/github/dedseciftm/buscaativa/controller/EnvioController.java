package io.github.dedseciftm.buscaativa.controller;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.AndamentoDoEnvioRequest;
import io.github.dedseciftm.buscaativa.dto.AndamentoDoEnvioResponse;
import io.github.dedseciftm.buscaativa.dto.ConfirmacaoDeEnvioRequest;
import io.github.dedseciftm.buscaativa.dto.ConfirmacaoDeEnvioResponse;
import io.github.dedseciftm.buscaativa.dto.IrregularesResponse;
import io.github.dedseciftm.buscaativa.dto.PreviaDoAluno;
import io.github.dedseciftm.buscaativa.dto.PreviaEmLoteRequest;
import io.github.dedseciftm.buscaativa.service.EnvioService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Preparação e confirmação do envio de mensagens aos responsáveis dos alunos irregulares. */
@RestController
@RequestMapping("/api/envio")
public class EnvioController {

	private final EnvioService service;

	public EnvioController(EnvioService service) {
		this.service = service;
	}

	/** Alunos irregulares da importação informada (ou da mais recente), com a situação do responsável de cada um. */
	@GetMapping("/irregulares")
	public IrregularesResponse irregulares(@RequestParam(required = false) UUID idImportacao) {
		return service.irregulares(idImportacao);
	}

	/** Prévia das mensagens para revisão; não grava nada. */
	@PostMapping("/previas")
	public List<PreviaDoAluno> previas(@Valid @RequestBody PreviaEmLoteRequest dados) {
		return service.previas(dados.idModelo(), dados.idsDosAlunos());
	}

	/** Andamento das mensagens informadas: quantas foram enviadas, quantas falharam e quais tiveram problema. */
	@PostMapping("/andamento")
	public AndamentoDoEnvioResponse andamento(@Valid @RequestBody AndamentoDoEnvioRequest dados) {
		return service.andamento(dados.ids());
	}

	/** Autoriza o envio: registra as mensagens revisadas, deixando de fora quem não tem responsável. */
	@PostMapping("/confirmar")
	public ConfirmacaoDeEnvioResponse confirmar(@Valid @RequestBody ConfirmacaoDeEnvioRequest dados) {
		return service.confirmar(dados);
	}

}
