package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.Setor;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface SetorMapper {
    SetorResponse toResponse(Setor entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "categorias", ignore = true)
    @Mapping(target = "usuarios", ignore = true)
    Setor toEntity(SetorRequest request);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(SetorRequest request, @MappingTarget Setor entity);
}
