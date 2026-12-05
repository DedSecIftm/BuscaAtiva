package io.github.dedseciftm.buscaativa.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.importacao.AlunoDoRelatorio;
import io.github.dedseciftm.buscaativa.model.FrequenciaImportada;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FrequenciaImportadaRepository extends JpaRepository<FrequenciaImportada, UUID> {

	/** A frequência mais recente do aluno, com a importação (e o período) já carregada. */
	@EntityGraph(attributePaths = "importacao")
	Optional<FrequenciaImportada> findFirstByAlunoIdDoAlunoOrderByImportacaoDataHoraDesc(String idDoAluno);

	/** Frequências de uma importação dos alunos ativos, com aluno e turma já carregados. */
	@Query("""
			select f from FrequenciaImportada f join fetch f.aluno a join fetch a.turma
			where f.importacao.id = :id and a.ativo = true
			order by a.nome""")
	List<FrequenciaImportada> doEnvio(@Param("id") UUID idDaImportacao);

	// As duas consultas montam o AlunoDoRelatorio direto no banco: com milhares de alunos, evita carregar entidades.

	@Query("""
			select new io.github.dedseciftm.buscaativa.importacao.AlunoDoRelatorio(a.idDoAluno, a.nome, a.turma.idTurma)
			from FrequenciaImportada f join f.aluno a
			where f.importacao.id = :id and f.alunoNovo = true
			order by a.nome""")
	List<AlunoDoRelatorio> alunosNovos(@Param("id") UUID idDaImportacao);

	@Query("""
			select new io.github.dedseciftm.buscaativa.importacao.AlunoDoRelatorio(a.idDoAluno, a.nome, a.turma.idTurma)
			from FrequenciaImportada f join f.aluno a
			where f.importacao.id = :id
			  and not exists (select 1 from Responsavel r where r.aluno = a)
			order by a.nome""")
	List<AlunoDoRelatorio> alunosSemResponsavel(@Param("id") UUID idDaImportacao);

}
