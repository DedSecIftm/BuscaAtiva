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

	/**
	 * Ids das mensagens pendentes que podem ser enviadas agora (nunca tentadas, ou cuja última tentativa foi antes de
	 * {@code tentadasAntesDe}), das mais antigas para as mais novas.
	 */
	@Query("""
			select m.id from Mensagem m
			where m.status = io.github.dedseciftm.buscaativa.model.StatusMensagem.PENDENTE
			  and (m.ultimaTentativaEm is null or m.ultimaTentativaEm < :tentadasAntesDe)
			order by m.criadoEm, m.id""")
	List<UUID> idsParaEnviar(@Param("tentadasAntesDe") java.time.Instant tentadasAntesDe,
			org.springframework.data.domain.Pageable limite);

}
