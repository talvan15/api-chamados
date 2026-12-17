package br.edu.ifrn.chamados.api.dto;

import br.edu.ifrn.chamados.model.*;

public record UsuarioResponse(Long id, String nome, String email, String matricula, TipoUsuario tipo, Long setorId,
                              String setorNome, boolean ativo) {
}
