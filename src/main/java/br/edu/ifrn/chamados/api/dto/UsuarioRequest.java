package br.edu.ifrn.chamados.api.dto;

import br.edu.ifrn.chamados.model.TipoUsuario;
import jakarta.validation.constraints.*;

public record UsuarioRequest(@NotBlank String nome, @Email @NotBlank String email, @NotBlank String matricula,
                             TipoUsuario tipo, Long setorId, @Size(min = 8, max = 72) String senha) {
}
