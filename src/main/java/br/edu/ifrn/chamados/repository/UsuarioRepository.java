package br.edu.ifrn.chamados.repository;

import br.edu.ifrn.chamados.model.Usuario;
import org.springframework.data.jpa.repository.*;

public interface UsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    @EntityGraph(attributePaths = "setor")
    java.util.Optional<Usuario> findByEmailIgnoreCase(String email);

    java.util.List<Usuario> findBySenha(String senha);

    boolean existsByTipo(br.edu.ifrn.chamados.model.TipoUsuario tipo);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByMatriculaIgnoreCase(String matricula);

    boolean existsBySetorId(Long setorId);
}
