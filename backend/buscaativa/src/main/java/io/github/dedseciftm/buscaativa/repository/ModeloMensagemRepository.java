package io.github.dedseciftm.buscaativa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.ModeloMensagem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModeloMensagemRepository extends JpaRepository<ModeloMensagem, UUID> {

	// A regra vai na mesma consulta, pois a resposta usa o nome dela.
	@EntityGraph(attributePaths = "regra")
	@Query("""
			select m from ModeloMensagem m
			where (:idRegra is null or m.regra.id = :idRegra)
			  and (:ativo is null or m.ativo = :ativo)
			order by m.criadoEm asc
			""")
	List<ModeloMensagem> filtrar(@Param("idRegra") UUID idRegra, @Param("ativo") Boolean ativo);

	@EntityGraph(attributePaths = "regra")
	Optional<ModeloMensagem> findWithRegraById(UUID id);

	boolean existsByRegraIdAndTituloIgnoreCase(UUID idRegra, String titulo);

	boolean existsByRegraIdAndTituloIgnoreCaseAndIdNot(UUID idRegra, String titulo, UUID id);

}
