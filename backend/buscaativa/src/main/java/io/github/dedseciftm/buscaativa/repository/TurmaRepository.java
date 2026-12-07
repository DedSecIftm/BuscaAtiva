package io.github.dedseciftm.buscaativa.repository;

import java.util.List;

import io.github.dedseciftm.buscaativa.model.Turma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TurmaRepository extends JpaRepository<Turma, String> {

	List<Turma> findAllByOrderByIdTurmaAsc();

	/** Conta pelo relacionamento Turma.alunos, direto no banco (sem carregar a lista). */
	@Query("select count(a) from Turma t join t.alunos a where t.idTurma = :id")
	long contarAlunos(@Param("id") String id);

}
