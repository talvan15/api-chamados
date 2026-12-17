package br.edu.ifrn.chamados.api.dto;

import br.edu.ifrn.chamados.model.*;

import java.time.LocalDateTime;
import java.util.*;

public record ChamadoResponse(Long id, String titulo, String descricao, String local, Prioridade prioridade,
                              StatusChamado status, LocalDateTime dataAbertura, LocalDateTime dataFechamento,
                              String solucao, Long solicitanteId, String solicitanteNome, Long categoriaId,
                              String categoriaNome, Long setorId, String setorNome, Long tecnicoId, String tecnicoNome,
                              List<InteracaoResponse> interacoes) {
}
