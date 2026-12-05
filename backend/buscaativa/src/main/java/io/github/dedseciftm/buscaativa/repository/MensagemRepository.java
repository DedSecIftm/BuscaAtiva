package io.github.dedseciftm.buscaativa.repository;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MensagemRepository extends JpaRepository<Mensagem, UUID> {

	// Aluno e regra vão na mesma consulta, pois a resposta usa os dois.
	@EntityGraph(attributePaths = { "aluno", "regra" })
	@Query("""
			select m from Mensagem m
			where (:idAluno is null or m.aluno.idDoAluno = :idAluno)
			  and (:idRegra is null or m.regra.id = :idRegra)
			  and (:status is null or m.status = :status)
			order by m.criadoEm desc
			""")
	List<Mensagem> filtrar(@Param("idAluno") String idAluno, @Param("idRegra") UUID idRegra,
			@Param("status") StatusMensagem status);

	@EntityGraph(attributePaths = { "aluno", "regra" })
	java.util.Optional<Mensagem> findWithAlunoAndRegraById(UUID id);

}
