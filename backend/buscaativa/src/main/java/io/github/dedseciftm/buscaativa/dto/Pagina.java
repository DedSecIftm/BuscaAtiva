package io.github.dedseciftm.buscaativa.dto;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

/**
 * Uma página de resultados. A numeração começa em 0 e o tamanho padrão é {@value #TAMANHO_PADRAO} itens, para que as
 * telas não carreguem milhares de linhas de uma vez.
 */
public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total, int totalDePaginas) {

	public static final int TAMANHO_PADRAO = 30;
	public static final int TAMANHO_MAXIMO = 100;

	/** Valores ausentes ou fora do intervalo caem nos limites: página 0 e tamanho entre 1 e {@value #TAMANHO_MAXIMO}. */
	public static Pageable solicitar(Integer pagina, Integer tamanho) {
		int p = pagina == null ? 0 : Math.max(pagina, 0);
		int t = tamanho == null ? TAMANHO_PADRAO : Math.min(Math.max(tamanho, 1), TAMANHO_MAXIMO);
		return PageRequest.of(p, t);
	}

	public static <E, T> Pagina<T> de(Page<E> pagina, Function<E, T> conversor) {
		return new Pagina<>(pagina.getContent().stream().map(conversor).toList(), pagina.getNumber(), pagina.getSize(),
				pagina.getTotalElements(), pagina.getTotalPages());
	}

}
