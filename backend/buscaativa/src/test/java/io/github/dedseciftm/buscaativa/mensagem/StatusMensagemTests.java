package io.github.dedseciftm.buscaativa.mensagem;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import io.github.dedseciftm.buscaativa.model.Aluno;
import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.NivelEscolar;
import io.github.dedseciftm.buscaativa.model.Periodo;
import io.github.dedseciftm.buscaativa.model.RegraIrregularidade;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import io.github.dedseciftm.buscaativa.model.TipoRegra;
import io.github.dedseciftm.buscaativa.model.Turma;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class StatusMensagemTests {

	private final Aluno aluno = new Aluno("A1", new Turma("T1", 2026, NivelEscolar.MEDIO, "REG", Periodo.MANHA), "Ana");
	private final RegraIrregularidade regra = new RegraIrregularidade("R", TipoRegra.SEGUIDAS, 3, null);

	@Test
	void tabelaDeTransicoes() {
		assertThat(StatusMensagem.PENDENTE.proximos()).containsExactlyInAnyOrder(StatusMensagem.ENVIADA,
				StatusMensagem.FALHA, StatusMensagem.CANCELADA);
		assertThat(StatusMensagem.ENVIADA.proximos()).containsExactlyInAnyOrder(StatusMensagem.ENTREGUE,
				StatusMensagem.FALHA);
	}

	@ParameterizedTest
	@EnumSource(value = StatusMensagem.class, names = { "ENTREGUE", "FALHA", "CANCELADA" })
	void statusFinaisNaoTemProximo(StatusMensagem status) {
		assertThat(status.proximos()).isEmpty();
		for (var outro : StatusMensagem.values()) {
			assertThat(status.podeIrPara(outro)).isFalse();
		}
	}

	@Test
	void nenhumStatusVoltaParaPendenteNemPermaneceNele() {
		for (var status : StatusMensagem.values()) {
			assertThat(status.podeIrPara(StatusMensagem.PENDENTE)).isFalse();
			assertThat(status.podeIrPara(status)).isFalse();
		}
	}

	@Test
	void mensagemNovaEstaPendenteSemDataDeEnvio() {
		var mensagem = new Mensagem(aluno, regra, "Olá");

		assertThat(mensagem.getStatus()).isEqualTo(StatusMensagem.PENDENTE);
		assertThat(mensagem.getEnviadoEm()).isNull();
	}

	@Test
	void soAPassagemParaEnviadaRegistraDataDeEnvio() {
		var agora = Instant.parse("2026-03-10T12:00:00Z");
		var cancelada = new Mensagem(aluno, regra, "Olá");
		cancelada.mudarStatus(StatusMensagem.CANCELADA, agora);
		var enviada = new Mensagem(aluno, regra, "Olá");
		enviada.mudarStatus(StatusMensagem.ENVIADA, agora);

		assertThat(cancelada.getEnviadoEm()).isNull();
		assertThat(enviada.getEnviadoEm()).isEqualTo(agora);
		enviada.mudarStatus(StatusMensagem.ENTREGUE, agora.plusSeconds(60));
		assertThat(enviada.getEnviadoEm()).isEqualTo(agora);
	}

	@Test
	void conteudoEmBrancoOuLongoDemaisEhInvalido() {
		var validator = Validation.buildDefaultValidatorFactory().getValidator();

		assertThat(validator.validate(new Mensagem(aluno, regra, "Olá"))).isEmpty();
		assertThat(validator.validate(new Mensagem(aluno, regra, " "))).hasSize(1);
		assertThat(validator.validate(new Mensagem(aluno, regra, "a".repeat(1001)))).hasSize(1);
		assertThat(validator.validate(new Mensagem(null, null, "Olá"))).hasSize(2);
	}

}
