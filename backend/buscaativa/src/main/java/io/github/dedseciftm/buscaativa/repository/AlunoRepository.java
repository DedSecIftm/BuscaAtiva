package io.github.dedseciftm.buscaativa.repository;

import java.util.List;

import io.github.dedseciftm.buscaativa.model.Aluno;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlunoRepository extends JpaRepository<Aluno, String> {

	// A turma vai na mesma consulta; sem isso, cada turma distinta seria buscada à parte.
	@EntityGraph(attributePaths = "turma")
	List<Aluno> findAllByOrderByNomeAsc();

	// Strings vazias no lugar de nulos: o PostgreSQL não consegue deduzir o tipo de um parâmetro de texto nulo.
	@EntityGraph(attributePaths = "turma")
	@Query("""
			select a from Aluno a
			where (:idTurma = '' or a.turma.idTurma = :idTurma)
			  and (:ativo is null or a.ativo = :ativo)
			  and (:busca = '' or lower(a.nome) like :busca escape '\\' or lower(a.idDoAluno) like :busca escape '\\')
			order by lower(a.nome), a.idDoAluno""")
	Page<Aluno> pesquisar(@Param("idTurma") String idTurma, @Param("ativo") Boolean ativo,
			@Param("busca") String busca, Pageable paginacao);

	@EntityGraph(attributePaths = "turma")
	List<Aluno> findAllByTurmaIdTurmaOrderByNomeAsc(String idTurma);

}
