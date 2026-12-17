package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.Interacao;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface InteracaoMapper {
    @Mapping(target = "autorId", source = "autor.id")
    @Mapping(target = "autorNome", source = "autor.nome")
    InteracaoResponse toResponse(Interacao entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "autor", ignore = true)
    @Mapping(target = "chamado", ignore = true)
    @Mapping(target = "dataHora", ignore = true)
    Interacao toEntity(InteracaoRequest request);

    java.util.List<InteracaoResponse> toResponseList(java.util.List<Interacao> itens);
}
