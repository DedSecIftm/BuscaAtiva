package io.github.dedseciftm.buscaativa.fila;

import java.util.Map;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.Pagina;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Filas de processamento: consulta ({@code ?status=AGUARDANDO_RESPONSAVEL} lista quem precisa de cadastro), contagem
 * por fila, nova tentativa das que falharam e retirada da fila. A correção dos dados (cadastrar o responsável) é feita
 * nos endpoints de alunos, e a pendência anda sozinha para a fila seguinte.
 */
@RestController
@RequestMapping("/api/pendencias")
public class PendenciaController {

	private final PendenciaService service;

	public PendenciaController(PendenciaService service) {
		this.service = service;
	}

	/** Itens da fila em páginas de 30 (até 100). */
	@GetMapping
	public Pagina<PendenciaResponse> listar(@RequestParam(required = false) StatusDaPendencia status,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamanho) {
		return service.pagina(status, pagina, tamanho);
	}

	/** Quantos itens há em cada fila; as filas vazias aparecem com zero. */
	@GetMapping("/resumo")
	public Map<StatusDaPendencia, Long> resumo() {
		return service.resumo();
	}

	/** Só vale para as que falharam; as etapas que já deram certo não são repetidas. */
	@PostMapping("/{id}/reenfileirar")
	public PendenciaResponse reenfileirar(@PathVariable UUID id) {
		return service.reenfileirar(id);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> remover(@PathVariable UUID id) {
		service.remover(id);
		return ResponseEntity.noContent().build();
	}

}
