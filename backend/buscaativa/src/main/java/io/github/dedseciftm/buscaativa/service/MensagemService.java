package io.github.dedseciftm.buscaativa.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.MensagemRequest;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.dto.Pagina;
import io.github.dedseciftm.buscaativa.exception.AlunoNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.MensagemNaoEncontradaException;
import io.github.dedseciftm.buscaativa.exception.RegraNaoEncontradaException;
import io.github.dedseciftm.buscaativa.exception.TransicaoDeStatusInvalidaException;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;

@Service
@Transactional(readOnly = true)
public class MensagemService {

	private static final Instant FIM_DOS_TEMPOS = Instant.parse("9999-01-01T00:00:00Z");

	private final MensagemRepository repository;
	private final AlunoRepository alunos;
	private final RegraRepository regras;
	private final ResponsavelRepository responsaveis;
	private final Clock relogio;

	public MensagemService(MensagemRepository repository, AlunoRepository alunos, RegraRepository regras,
			ResponsavelRepository responsaveis, Clock relogio) {
		this.responsaveis = responsaveis;
		this.repository = repository;
		this.alunos = alunos;
		this.regras = regras;
		this.relogio = relogio;
	}

	/**
	 * Uma página de mensagens, das mais recentes para as mais antigas. Filtros opcionais: aluno (matrícula exata em
	 * {@code idAluno} ou trecho do nome ou da matrícula em {@code busca}), regra, status e período de criação ({@code de}
	 * e {@code ate}, ambos inclusive).
	 */
	public Pagina<MensagemResponse> listar(String idAluno, String busca, UUID idRegra, StatusMensagem status,
			LocalDate de, LocalDate ate, Integer pagina, Integer tamanho) {
		if (de != null && ate != null && ate.isBefore(de)) {
			throw new ErrorResponseException(HttpStatus.BAD_REQUEST,
					ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "A data final é anterior à inicial."), null);
		}
		var zona = relogio.getZone();
		var inicio = de == null ? Instant.EPOCH : de.atStartOfDay(zona).toInstant();
		var fim = ate == null ? FIM_DOS_TEMPOS : ate.plusDays(1).atStartOfDay(zona).toInstant();
		var resultado = repository.filtrar(idAluno == null ? "" : idAluno.trim(), PadraoDeBusca.de(busca), idRegra,
				status, inicio, fim, Pagina.solicitar(pagina, tamanho));
		return Pagina.de(resultado, MensagemResponse::de);
	}

	/** Quantas mensagens há em cada situação; as situações sem mensagem aparecem com zero. */
	public Map<StatusMensagem, Long> resumo() {
		var total = new EnumMap<StatusMensagem, Long>(StatusMensagem.class);
		for (var status : StatusMensagem.values()) {
			total.put(status, 0L);
		}
		repository.contarPorStatus().forEach(linha -> total.put((StatusMensagem) linha[0], (Long) linha[1]));
		return total;
	}

	public MensagemResponse buscar(UUID id) {
		return MensagemResponse.de(encontrar(id));
	}

	@Transactional
	public MensagemResponse criar(MensagemRequest dados) {
		var aluno = alunos.findById(dados.idDoAluno()).orElseThrow(() -> new AlunoNaoEncontradoException(dados.idDoAluno()));
		var regra = regras.findById(dados.idRegra()).orElseThrow(() -> new RegraNaoEncontradaException(dados.idRegra()));
		var destinatario = responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc(aluno.getIdDoAluno()).stream().findFirst()
			.orElse(null);
		var mensagem = repository.saveAndFlush(new Mensagem(aluno, regra, dados.conteudo().trim(), destinatario));
		return MensagemResponse.de(mensagem);
	}

	@Transactional
	public MensagemResponse mudarStatus(UUID id, StatusMensagem novo) {
		var mensagem = encontrar(id);
		if (!mensagem.getStatus().podeIrPara(novo)) {
			throw new TransicaoDeStatusInvalidaException(mensagem.getStatus(), novo);
		}
		mensagem.mudarStatus(novo, Instant.now(relogio));
		return MensagemResponse.de(mensagem);
	}

	private Mensagem encontrar(UUID id) {
		return repository.findWithAlunoAndRegraById(id).orElseThrow(() -> new MensagemNaoEncontradaException(id));
	}

}
