package io.github.dedseciftm.buscaativa.service;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.dto.ModeloMensagemRequest;
import io.github.dedseciftm.buscaativa.dto.ModeloMensagemResponse;
import io.github.dedseciftm.buscaativa.exception.ModeloDuplicadoException;
import io.github.dedseciftm.buscaativa.exception.ModeloNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.RegraNaoEncontradaException;
import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.RegraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ModeloMensagemService {

	private final ModeloMensagemRepository repository;
	private final RegraRepository regras;

	public ModeloMensagemService(ModeloMensagemRepository repository, RegraRepository regras) {
		this.repository = repository;
		this.regras = regras;
	}

	public List<ModeloMensagemResponse> listar(UUID idRegra, Boolean ativo) {
		return repository.filtrar(idRegra, ativo).stream().map(ModeloMensagemResponse::de).toList();
	}

	public ModeloMensagemResponse buscar(UUID id) {
		return ModeloMensagemResponse.de(encontrar(id));
	}

	@Transactional
	public ModeloMensagemResponse criar(ModeloMensagemRequest dados) {
		var regra = encontrarRegra(dados.idRegra());
		var titulo = dados.titulo().trim();
		if (repository.existsByRegraIdAndTituloIgnoreCase(regra.getId(), titulo)) {
			throw new ModeloDuplicadoException(titulo);
		}
		var modelo = new ModeloMensagem(titulo, dados.conteudo().trim(), regra);
		if (dados.ativo() != null) {
			modelo.setAtivo(dados.ativo());
		}
		return ModeloMensagemResponse.de(repository.saveAndFlush(modelo));
	}

	@Transactional
	public ModeloMensagemResponse atualizar(UUID id, ModeloMensagemRequest dados) {
		var modelo = encontrar(id);
		var regra = encontrarRegra(dados.idRegra());
		var titulo = dados.titulo().trim();
		if (repository.existsByRegraIdAndTituloIgnoreCaseAndIdNot(regra.getId(), titulo, id)) {
			throw new ModeloDuplicadoException(titulo);
		}
		modelo.setTitulo(titulo);
		modelo.setConteudo(dados.conteudo().trim());
		modelo.setRegra(regra);
		if (dados.ativo() != null) {
			modelo.setAtivo(dados.ativo());
		}
		return ModeloMensagemResponse.de(modelo);
	}

	@Transactional
	public ModeloMensagemResponse definirAtivo(UUID id, boolean ativo) {
		var modelo = encontrar(id);
		modelo.setAtivo(ativo);
		return ModeloMensagemResponse.de(modelo);
	}

	private ModeloMensagem encontrar(UUID id) {
		return repository.findWithRegraById(id).orElseThrow(() -> new ModeloNaoEncontradoException(id));
	}

	private RegraIrregularidade encontrarRegra(UUID id) {
		return regras.findById(id).orElseThrow(() -> new RegraNaoEncontradaException(id));
	}

}
