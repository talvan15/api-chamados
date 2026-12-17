package br.edu.ifrn.chamados.api.dto;

import java.time.LocalDateTime;

public record InteracaoResponse(Long id, String texto, LocalDateTime dataHora, Long autorId, String autorNome) {
}
