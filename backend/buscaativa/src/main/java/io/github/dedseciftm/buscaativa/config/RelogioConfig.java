package io.github.dedseciftm.buscaativa.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio do sistema no fuso da escola. O servidor (ou o container) costuma rodar em UTC, e "hoje" em UTC já é amanhã
 * a partir das 21h no Brasil. Como bean, também pode ser trocado nos testes.
 */
@Configuration
public class RelogioConfig {

	@Bean
	public Clock relogio() {
		return Clock.system(ZoneId.of("America/Sao_Paulo"));
	}

}
