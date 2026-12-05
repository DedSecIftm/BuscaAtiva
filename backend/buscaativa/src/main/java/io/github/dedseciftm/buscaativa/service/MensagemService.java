package io.github.dedseciftm.buscaativa.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.MensagemRequest;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.exception.AlunoNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.MensagemNaoEncontradaException;
import io.github.dedseciftm.buscaativa.exception.RegraNaoEncontradaException;
import io.github.dedseciftm.buscaativa.exception.TransicaoDeStatusInvalidaException;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MensagemService {

	private final MensagemRepository repository;
	private final AlunoRepository alunos;
	private final RegraRepository regras;
	private final Clock relogio;

	public MensagemService(MensagemRepository repository, AlunoRepository alunos, RegraRepository regras, Clock relogio) {
		this.repository = repository;
		this.alunos = alunos;
		this.regras = regras;
		this.relogio = relogio;
	}

	public List<MensagemResponse> listar(String idAluno, UUID idRegra, StatusMensagem status) {
		return repository.filtrar(idAluno, idRegra, status).stream().map(MensagemResponse::de).toList();
	}

	public MensagemResponse buscar(UUID id) {
		return MensagemResponse.de(encontrar(id));
	}

	@Transactional
	public MensagemResponse criar(MensagemRequest dados) {
		var aluno = alunos.findById(dados.idDoAluno()).orElseThrow(() -> new AlunoNaoEncontradoException(dados.idDoAluno()));
		var regra = regras.findById(dados.idRegra()).orElseThrow(() -> new RegraNaoEncontradaException(dados.idRegra()));
		var mensagem = repository.saveAndFlush(new Mensagem(aluno, regra, dados.conteudo().trim()));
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
