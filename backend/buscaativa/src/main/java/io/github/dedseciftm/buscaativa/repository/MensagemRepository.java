package io.github.dedseciftm.buscaativa.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.Mensagem;
import io.github.dedseciftm.buscaativa.model.StatusMensagem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MensagemRepository extends JpaRepository<Mensagem, UUID> {

	// Aluno, turma e regra vão na mesma consulta, pois a resposta usa os três. Texto e datas nunca chegam nulos (o
	// PostgreSQL não deduz o tipo de um parâmetro nulo): o texto vazio e o intervalo amplo equivalem a "sem filtro".
	@EntityGraph(attributePaths = { "aluno", "aluno.turma", "regra" })
	@Query("""
			select m from Mensagem m
			where (:idAluno = '' or m.aluno.idDoAluno = :idAluno)
			  and (:busca = '' or lower(m.aluno.nome) like :busca escape '\\'
			       or lower(m.aluno.idDoAluno) like :busca escape '\\')
			  and (:idRegra is null or m.regra.id = :idRegra)
			  and (:status is null or m.status = :status)
			  and m.criadoEm >= :de and m.criadoEm < :ate
			order by m.criadoEm desc, m.id""")
	Page<Mensagem> filtrar(@Param("idAluno") String idAluno, @Param("busca") String busca,
			@Param("idRegra") UUID idRegra, @Param("status") StatusMensagem status, @Param("de") Instant de,
			@Param("ate") Instant ate, Pageable paginacao);

	@Query("select m.status, count(m) from Mensagem m group by m.status")
	List<Object[]> contarPorStatus();

	@EntityGraph(attributePaths = { "aluno", "aluno.turma", "regra" })
	Optional<Mensagem> findWithAlunoAndRegraById(UUID id);

	/** As mensagens informadas, já com o aluno, para acompanhar o andamento de um envio. */
	@Query("select m from Mensagem m join fetch m.aluno where m.id in :ids")
	List<Mensagem> buscarComAluno(@Param("ids") Collection<UUID> ids);

	/**
	 * Ids das mensagens pendentes que podem ser enviadas agora (nunca tentadas, ou cuja última tentativa foi antes de
	 * {@code tentadasAntesDe}), das mais antigas para as mais novas.
	 */
	@Query("""
			select m.id from Mensagem m
			where m.status = io.github.dedseciftm.buscaativa.model.StatusMensagem.PENDENTE
			  and (m.ultimaTentativaEm is null or m.ultimaTentativaEm < :tentadasAntesDe)
			order by m.criadoEm, m.id""")
	List<UUID> idsParaEnviar(@Param("tentadasAntesDe") Instant tentadasAntesDe, Pageable limite);

}
