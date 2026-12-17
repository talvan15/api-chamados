package br.edu.ifrn.chamados.api.dto;

import jakarta.validation.constraints.*;

public record RegistroRequest(@NotBlank String nome, @NotBlank @Email String email, @NotBlank String matricula,
                              @NotBlank @Size(min = 8, max = 72) String senha) {
}
