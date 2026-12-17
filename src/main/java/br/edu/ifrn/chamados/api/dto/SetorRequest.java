package br.edu.ifrn.chamados.api.dto;

import jakarta.validation.constraints.NotBlank;

public record SetorRequest(@NotBlank String nome, @NotBlank @jakarta.validation.constraints.Size(max = 20) String sigla) {
}
