package io.github.dedseciftm.buscaativa.repository;

import java.util.List;
import java.util.UUID;

import io.github.dedseciftm.buscaativa.model.ErroDaImportacao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ErroDaImportacaoRepository extends JpaRepository<ErroDaImportacao, UUID> {

	List<ErroDaImportacao> findAllByImportacaoIdOrderByNumeroDaLinhaAsc(UUID idDaImportacao);

}
