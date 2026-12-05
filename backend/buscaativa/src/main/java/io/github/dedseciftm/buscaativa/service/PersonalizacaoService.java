package io.github.dedseciftm.buscaativa.service;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import io.github.dedseciftm.buscaativa.dto.MensagemRequest;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.dto.PreviaDeMensagemResponse;
import io.github.dedseciftm.buscaativa.dto.VariavelResponse;
import io.github.dedseciftm.buscaativa.exception.AlunoNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.ModeloNaoEncontradoException;
import io.github.dedseciftm.buscaativa.exception.PersonalizacaoImpossivelException;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import io.github.dedseciftm.buscaativa.personalizacao.DadosDaMensagem;
import io.github.dedseciftm.buscaativa.personalizacao.PersonalizadorDeMensagem;
import io.github.dedseciftm.buscaativa.personalizacao.VariavelDeMensagem;
import io.github.dedseciftm.buscaativa.personalizacao.VariavelDeMensagem.Fonte;
import io.github.dedseciftm.buscaativa.repository.AlunoRepository;
import io.github.dedseciftm.buscaativa.repository.FrequenciaImportadaRepository;
import io.github.dedseciftm.buscaativa.repository.ModeloMensagemRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Monta a mensagem de um aluno a partir de um modelo, preenchendo as variáveis com os dados dele. */
@Service
@Transactional(readOnly = true)
public class PersonalizacaoService {

	private final ModeloMensagemRepository modelos;
	private final AlunoRepository alunos;
	private final ResponsavelRepository responsaveis;
	private final FrequenciaImportadaRepository frequencias;
	private final MensagemService mensagens;

	public PersonalizacaoService(ModeloMensagemRepository modelos, AlunoRepository alunos,
			ResponsavelRepository responsaveis, FrequenciaImportadaRepository frequencias, MensagemService mensagens) {
		this.modelos = modelos;
		this.alunos = alunos;
		this.responsaveis = responsaveis;
		this.frequencias = frequencias;
		this.mensagens = mensagens;
	}

	public List<VariavelResponse> variaveis() {
		return Arrays.stream(VariavelDeMensagem.values()).map(VariavelResponse::de).toList();
	}

	public PreviaDeMensagemResponse previa(UUID idModelo, String idDoAluno) {
		var modelo = encontrarModelo(idModelo);
		return new PreviaDeMensagemResponse(idModelo, idDoAluno, personalizar(modelo, idDoAluno));
	}

	/** Cria uma mensagem PENDENTE com o texto já preenchido; só modelos ativos podem ser usados. */
	@Transactional
	public MensagemResponse gerar(UUID idModelo, String idDoAluno) {
		var modelo = encontrarModelo(idModelo);
		if (!modelo.isAtivo()) {
			throw new PersonalizacaoImpossivelException("O modelo \"" + modelo.getTitulo() + "\" está desativado.");
		}
		var conteudo = personalizar(modelo, idDoAluno);
		return mensagens.criar(new MensagemRequest(idDoAluno, modelo.getRegra().getId(), conteudo));
	}

	/** Texto do modelo preenchido para o aluno; falha com 409 se faltar algum dado que o modelo usa. */
	public String personalizar(ModeloMensagem modelo, String idDoAluno) {
		var aluno = alunos.findById(idDoAluno).orElseThrow(() -> new AlunoNaoEncontradoException(idDoAluno));
		var responsavel = responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc(idDoAluno).stream().findFirst().orElse(null);
		var frequencia = frequencias.findFirstByAlunoIdDoAlunoOrderByImportacaoDataHoraDesc(idDoAluno).orElse(null);

		var faltando = PersonalizadorDeMensagem.variaveisUsadas(modelo.getConteudo()).stream()
			.map(VariavelDeMensagem::fonte)
			.filter(f -> (f == Fonte.RESPONSAVEL && responsavel == null) || (f == Fonte.FREQUENCIA && frequencia == null))
			.distinct()
			.map(Fonte::descricao)
			.collect(Collectors.joining(" e "));
		if (!faltando.isEmpty()) {
			throw new PersonalizacaoImpossivelException(
					"O modelo precisa de " + faltando + ", mas o aluno " + aluno.getNome() + " não tem.");
		}

		var texto = PersonalizadorDeMensagem.personalizar(modelo.getConteudo(),
				new DadosDaMensagem(aluno, responsavel, frequencia, modelo.getRegra()));
		if (texto.length() > Mensagem.CONTEUDO_MAX) {
			throw new PersonalizacaoImpossivelException(
					"A mensagem personalizada passou de " + Mensagem.CONTEUDO_MAX + " caracteres. Encurte o modelo.");
		}
		return texto;
	}

	private ModeloMensagem encontrarModelo(UUID id) {
		return modelos.findWithRegraById(id).orElseThrow(() -> new ModeloNaoEncontradoException(id));
	}

}
