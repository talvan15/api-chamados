package br.edu.ifrn.chamados.api.dto;

public record TokenResponse(String token, java.time.Instant expiraEm) {
}
