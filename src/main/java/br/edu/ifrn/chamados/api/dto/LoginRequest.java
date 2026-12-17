package br.edu.ifrn.chamados.api.dto;

import jakarta.validation.constraints.*;

public record LoginRequest(@NotBlank @Email String email, @NotBlank String senha) {
}
