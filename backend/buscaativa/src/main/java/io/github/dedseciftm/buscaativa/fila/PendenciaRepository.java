package io.github.dedseciftm.buscaativa.fila;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PendenciaRepository extends JpaRepository<Pendencia, UUID> {

	List<Pendencia> findAllByAlunoIdDoAlunoIn(Collection<String> idsDosAlunos);

	Optional<Pendencia> findByAlunoIdDoAluno(String idDoAluno);

	void deleteByAlunoIdDoAluno(String idDoAluno);

	// Traz aluno e turma junto: a listagem monta o DTO fora da sessão (open-in-view desligado).
	@Query("""
			select p from Pendencia p join fetch p.aluno a join fetch a.turma
			where (:status is null or p.status = :status) order by p.criadoEm asc""")
	List<Pendencia> listar(@Param("status") StatusDaPendencia status);

	@Query(value = """
			select p from Pendencia p join fetch p.aluno a join fetch a.turma
			where (:status is null or p.status = :status) order by p.criadoEm asc, p.id asc""",
			countQuery = "select count(p) from Pendencia p where (:status is null or p.status = :status)")
	Page<Pendencia> pagina(@Param("status") StatusDaPendencia status, Pageable paginacao);

	@Query("select p from Pendencia p join fetch p.aluno a join fetch a.turma where p.id = :id")
	Optional<Pendencia> carregar(@Param("id") UUID id);

	@Query("select p.aluno.idDoAluno from Pendencia p where p.status in :status")
	List<String> idsDosAlunosComStatus(@Param("status") Collection<StatusDaPendencia> status);

	@Query("select p.id from Pendencia p where p.status = :status order by p.criadoEm asc")
	List<UUID> idsComStatus(@Param("status") StatusDaPendencia status);

	@Query("select p.status, count(p) from Pendencia p group by p.status")
	List<Object[]> contarPorStatus();

}
