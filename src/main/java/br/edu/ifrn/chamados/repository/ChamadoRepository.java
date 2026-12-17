package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.model.Chamado;
import org.springframework.data.jpa.repository.*;

public interface ChamadoRepository extends JpaRepository<Chamado, Long>, JpaSpecificationExecutor<Chamado> {
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Chamado c where c.id = ?1")
    java.util.Optional<Chamado> buscarParaAtualizar(Long id);

    boolean existsByTecnicoIdAndStatus(Long id, br.edu.ifrn.chamados.model.StatusChamado status);

    boolean existsByCategoriaId(Long id);
}
