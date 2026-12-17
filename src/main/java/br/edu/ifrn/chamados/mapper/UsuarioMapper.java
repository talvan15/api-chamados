package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.Usuario;
import org.mapstruct.*;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {
    @Mapping(target = "setorId", source = "setor.id")
    @Mapping(target = "setorNome", source = "setor.nome")
    UsuarioResponse toResponse(Usuario entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "setor", ignore = true)
    @Mapping(target = "senha", ignore = true)
    @Mapping(target = "ativo", ignore = true)
    @Mapping(target = "chamadosAbertos", ignore = true)
    @Mapping(target = "chamadosAtribuidos", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    Usuario toEntity(UsuarioRequest request);

    @InheritConfiguration(name = "toEntity")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void atualizar(UsuarioRequest request, @MappingTarget Usuario entity);
}
