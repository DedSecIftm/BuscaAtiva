package io.github.dedseciftm.buscaativa.comunicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.MotivoDaFalha;
import io.github.dedseciftm.buscaativa.comunicacao.ResultadoDoEnvio.Natureza;
import io.github.dedseciftm.buscaativa.dto.MensagemResponse;
import io.github.dedseciftm.buscaativa.fila.PendenciaService;
import io.github.dedseciftm.buscaativa.exception.MensagemNaoEncontradaException;
import io.github.dedseciftm.buscaativa.exception.TransicaoDeStatusInvalidaException;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.repository.MensagemRepository;
import io.github.dedseciftm.buscaativa.repository.ResponsavelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Regras de negócio do envio de uma mensagem, sem saber nada do provedor: escolhe o destinatário, prepara o telefone,
 * pede o envio ao {@link ServicoComunicacao} e decide o que acontece com a mensagem conforme o resultado.
 *
 * <ul>
 * <li>Enviada: a mensagem vira ENVIADA e guarda o id do provedor.</li>
 * <li>Falha definitiva (número sem WhatsApp, sem responsável): vira FALHA.</li>
 * <li>Falha temporária (provedor fora do ar): continua PENDENTE e é tentada de novo mais tarde, até o máximo de
 * tentativas; depois vira FALHA.</li>
 * <li>Problema de configuração (sem provedor, chave recusada): continua PENDENTE, sem gastar tentativa.</li>
 * </ul>
 *
 * <p>
 * A chamada ao provedor acontece fora de transação, para não segurar conexão do banco durante a espera pela rede.
 */
@Service
public class EnvioDeMensagemService {

	/** Resultado de uma tentativa: a mensagem como ficou e o que o provedor respondeu. */
	public record Tentativa(MensagemResponse mensagem, ResultadoDoEnvio resultado) {
	}

	private record Preparada(String texto, String telefoneCadastrado) {
	}

	private final MensagemRepository mensagens;
	private final ResponsavelRepository responsaveis;
	private final ServicoComunicacao comunicacao;
	private final ComunicacaoProperties propriedades;
	private final TransactionTemplate transacao;
	private final Clock relogio;
	private final PendenciaService pendencias;

	public EnvioDeMensagemService(MensagemRepository mensagens, ResponsavelRepository responsaveis,
			ServicoComunicacao comunicacao, ComunicacaoProperties propriedades, TransactionTemplate transacao,
			Clock relogio, PendenciaService pendencias) {
		this.mensagens = mensagens;
		this.responsaveis = responsaveis;
		this.comunicacao = comunicacao;
		this.propriedades = propriedades;
		this.transacao = transacao;
		this.relogio = relogio;
		this.pendencias = pendencias;
	}

	/**
	 * Tenta enviar uma mensagem pendente.
	 *
	 * @throws TransicaoDeStatusInvalidaException se a mensagem não está pendente
	 */
	public Tentativa enviar(UUID id) {
		var preparada = transacao.execute(status -> preparar(id));

		ResultadoDoEnvio resultado;
		var telefone = Telefones.normalizar(preparada.telefoneCadastrado());
		if (preparada.telefoneCadastrado() == null) {
			resultado = ResultadoDoEnvio.falha(MotivoDaFalha.SEM_DESTINATARIO, "O aluno não tem responsável cadastrado.");
		}
		else if (telefone.isEmpty()) {
			resultado = ResultadoDoEnvio.falha(MotivoDaFalha.NUMERO_INVALIDO,
					"O telefone do responsável não é um número brasileiro válido.");
		}
		else {
			resultado = comunicacao.enviar(new MensagemParaEnvio(telefone.get(), preparada.texto(), id.toString()));
		}

		var depois = transacao.execute(status -> aplicar(id, resultado));
		return new Tentativa(depois, resultado);
	}

	/** Lê o que o envio precisa, numa transação curta. Só mensagens pendentes podem ser enviadas. */
	private Preparada preparar(UUID id) {
		var mensagem = mensagens.findWithAlunoAndRegraById(id).orElseThrow(() -> new MensagemNaoEncontradaException(id));
		if (mensagem.getStatus() != StatusMensagem.PENDENTE) {
			throw new TransicaoDeStatusInvalidaException(mensagem.getStatus(), StatusMensagem.ENVIADA);
		}
		// O destinatário é o gravado na mensagem ao registrá-la. Mensagens antigas, sem ele, usam o primeiro responsável do
		// aluno por ordem de nome.
		var telefone = mensagem.getDestinatarioTelefone() != null ? mensagem.getDestinatarioTelefone()
				: responsaveis.findAllByAlunoIdDoAlunoOrderByNomeAsc(mensagem.getAluno().getIdDoAluno())
					.stream()
					.findFirst()
					.map(r -> r.getTelefone())
					.orElse(null);
		return new Preparada(mensagem.getConteudo(), telefone);
	}

	private MensagemResponse aplicar(UUID id, ResultadoDoEnvio resultado) {
		var mensagem = mensagens.findWithAlunoAndRegraById(id).orElseThrow(() -> new MensagemNaoEncontradaException(id));
		// Se a mensagem foi cancelada enquanto o envio estava em andamento, o estado dela não é mexido.
		if (mensagem.getStatus() != StatusMensagem.PENDENTE) {
			return MensagemResponse.de(mensagem);
		}
		Instant agora = Instant.now(relogio);
		switch (resultado) {
			case ResultadoDoEnvio.Enviada enviada -> mensagem.registrarEnvio(enviada.idNoProvedor(), agora);
			case ResultadoDoEnvio.NaoEnviada falha -> {
				if (falha.motivo().natureza() == Natureza.CONFIGURACAO) {
					mensagem.registrarProblemaDeConfiguracao(falha.detalhe());
				}
				else {
					mensagem.registrarFalha(falha.detalhe(), falha.motivo().natureza() == Natureza.DEFINITIVA,
							propriedades.envio().maximoDeTentativas(), agora);
				}
			}
		}
		// A pendência do aluno acompanha o resultado final da mensagem (Filas: Processados ou Com falha).
		if (mensagem.getStatus() == StatusMensagem.ENVIADA) {
			pendencias.aoEnviar(mensagem.getAluno().getIdDoAluno());
		}
		else if (mensagem.getStatus() == StatusMensagem.FALHA) {
			pendencias.aoFalhar(mensagem.getAluno().getIdDoAluno(), mensagem.getErroDeEnvio());
		}
		return MensagemResponse.de(mensagem);
	}

}
