package io.github.dedseciftm.buscaativa.fila;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.exception.PendenciaNaoEncontradaException;
import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Decide em qual fila cada aluno entra: sem responsável espera o cadastro; com responsável vai para o envio. Há uma
 * pendência por aluno, reaproveitada a cada importação.
 */
@Service
@Transactional(readOnly = true)
public class PendenciaService {

	private static final int TAMANHO_DO_LOTE = 1000;

	private final PendenciaRepository pendencias;
	private final ResponsavelRepository responsaveis;

	public PendenciaService(PendenciaRepository pendencias, ResponsavelRepository responsaveis) {
		this.pendencias = pendencias;
		this.responsaveis = responsaveis;
	}

	public List<PendenciaResponse> listar(StatusDaPendencia status) {
		return pendencias.listar(status).stream().map(PendenciaResponse::de).toList();
	}

	/** Uma página da fila, do item mais antigo para o mais novo. */
	public Pagina<PendenciaResponse> pagina(StatusDaPendencia status, Integer pagina, Integer tamanho) {
		return Pagina.de(pendencias.pagina(status, Pagina.solicitar(pagina, tamanho)), PendenciaResponse::de);
	}

	/** Os alunos já precisam estar salvos. Se um aluno aparece duas vezes, vale a última ocorrência. */
	@Transactional
	public ResumoDasFilas registrar(Collection<DadosDaPendencia> linhas) {
		var comResponsavel = new HashSet<String>();
		responsaveis.contarPorAluno().forEach(c -> comResponsavel.add(c.getIdDoAluno()));
		return registrar(linhas, comResponsavel);
	}

	/**
	 * Variante para quem já sabe quais alunos têm responsável, como a importação, que calcula isso antes das inserções:
	 * consultar o banco depois delas, na mesma transação, deixa o PostgreSQL sem estatísticas das linhas novas.
	 */
	@Transactional
	public ResumoDasFilas registrar(Collection<DadosDaPendencia> linhas, Set<String> comResponsavel) {
		var porAluno = new HashMap<String, DadosDaPendencia>();
		linhas.forEach(l -> porAluno.put(l.aluno().getIdDoAluno(), l));

		// Uma consulta por lote de ids para o arquivo todo, em vez de uma por aluno. O PostgreSQL aceita no máximo
		// 32.767 parâmetros por consulta, então não dá para mandar todos os ids de uma vez.
		var existentes = new HashMap<String, Pendencia>();
		var ids = List.copyOf(porAluno.keySet());
		for (int i = 0; i < ids.size(); i += TAMANHO_DO_LOTE) {
			var lote = ids.subList(i, Math.min(i + TAMANHO_DO_LOTE, ids.size()));
			pendencias.findAllByAlunoIdDoAlunoIn(lote).forEach(p -> existentes.put(p.getAluno().getIdDoAluno(), p));
		}

		var novas = new ArrayList<Pendencia>();
		int aguardando = 0;
		int naFila = 0;
		for (var dados : porAluno.values()) {
			var id = dados.aluno().getIdDoAluno();
			var status = comResponsavel.contains(id) ? StatusDaPendencia.NA_FILA_DE_ENVIO
					: StatusDaPendencia.AGUARDANDO_RESPONSAVEL;
			if (status == StatusDaPendencia.NA_FILA_DE_ENVIO) {
				naFila++;
			}
			else {
				aguardando++;
			}
			var existente = existentes.get(id);
			if (existente == null) {
				novas.add(new Pendencia(dados.aluno(), dados.faltas(), dados.percentualPresenca(), status));
			}
			else {
				existente.atualizar(dados.faltas(), dados.percentualPresenca(), status);
			}
		}
		pendencias.saveAll(novas);
		return new ResumoDasFilas(aguardando, naFila);
	}

	/** Quantos itens há em cada fila; as filas vazias aparecem com zero. */
	public Map<StatusDaPendencia, Long> resumo() {
		var total = new EnumMap<StatusDaPendencia, Long>(StatusDaPendencia.class);
		for (var status : StatusDaPendencia.values()) {
			total.put(status, 0L);
		}
		pendencias.contarPorStatus().forEach(linha -> total.put((StatusDaPendencia) linha[0], (Long) linha[1]));
		return total;
	}

	/** Tira o item da fila (em qualquer uma). Se o aluno continuar na planilha, volta na próxima importação. */
	@Transactional
	public void remover(UUID id) {
		pendencias.delete(pendencias.findById(id).orElseThrow(() -> new PendenciaNaoEncontradaException(id)));
	}

	/** Pendências do aluno não fazem mais sentido, por exemplo quando ele é inativado. */
	@Transactional
	public void removerDoAluno(String idDoAluno) {
		pendencias.deleteByAlunoIdDoAluno(idDoAluno);
	}

	/**
	 * Tenta de novo um item que falhou. Se o aluno ficou sem responsável nesse meio-tempo, ele vai para a fila de espera
	 * em vez da de envio.
	 */
	@Transactional
	public PendenciaResponse reenfileirar(UUID id) {
		var pendencia = pendencias.carregar(id).orElseThrow(() -> new PendenciaNaoEncontradaException(id));
		if (pendencia.getStatus() != StatusDaPendencia.FALHOU) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Só é possível tentar de novo os itens que falharam.");
		}
		pendencia.reenfileirar();
		if (responsaveis.countByAlunoIdDoAluno(pendencia.getAluno().getIdDoAluno()) == 0) {
			pendencia.mudarStatus(StatusDaPendencia.AGUARDANDO_RESPONSAVEL);
		}
		return PendenciaResponse.de(pendencia);
	}

	/** A mensagem do aluno foi enviada: a pendência vai para "Processados". */
	@Transactional
	public void aoEnviar(String idDoAluno) {
		naFila(idDoAluno).ifPresent(Pendencia::concluir);
	}

	/** A mensagem do aluno falhou de vez: a pendência vai para "Com falha", com o motivo. */
	@Transactional
	public void aoFalhar(String idDoAluno, String motivo) {
		naFila(idDoAluno).ifPresent(p -> p.falhar(motivo));
	}

	/**
	 * Alunos que estão na fila de envio ou esperando o responsável: só eles aparecem em preparar envio. Quem foi
	 * processado, falhou ou foi retirado da fila não aparece.
	 */
	public Set<String> idsNaFila() {
		return new HashSet<>(pendencias
			.idsDosAlunosComStatus(List.of(StatusDaPendencia.NA_FILA_DE_ENVIO, StatusDaPendencia.AGUARDANDO_RESPONSAVEL)));
	}

	private java.util.Optional<Pendencia> naFila(String idDoAluno) {
		return pendencias.findByAlunoIdDoAluno(idDoAluno).filter(p -> p.getStatus() == StatusDaPendencia.NA_FILA_DE_ENVIO);
	}

	/** Chamado quando um responsável é cadastrado: se o aluno esperava por isso, a mensagem entra na fila de envio. */
	@Transactional
	public void responsavelCadastrado(Aluno aluno) {
		pendencias.findByAlunoIdDoAluno(aluno.getIdDoAluno())
			.filter(p -> p.getStatus() == StatusDaPendencia.AGUARDANDO_RESPONSAVEL)
			.ifPresent(p -> p.mudarStatus(StatusDaPendencia.NA_FILA_DE_ENVIO));
	}

}
