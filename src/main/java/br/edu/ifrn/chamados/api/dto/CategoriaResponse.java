package br.edu.ifrn.chamados.api.dto;

public record CategoriaResponse(Long id, String nome, String descricao, Long setorId, String setorNome) {
}
