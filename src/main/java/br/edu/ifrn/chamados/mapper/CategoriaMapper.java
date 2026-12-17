package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.Categoria;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface CategoriaMapper {
    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    CategoriaResponse toResponse(Categoria entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "chamados", ignore = true)
    Categoria toEntity(CategoriaRequest request);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(CategoriaRequest request, @MappingTarget Categoria entity);
}
