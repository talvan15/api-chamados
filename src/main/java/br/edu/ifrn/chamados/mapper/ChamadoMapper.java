package br.edu.ifrn.chamados.mapper;

import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.Chamado;
import org.mapstruct.*;

@Mapper(componentModel = "spring", uses = InteracaoMapper.class)
public interface ChamadoMapper {
    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "solicitanteNome", source = "solicitante.nome")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    @Mapping(target = "tecnicoNome", source = "tecnico.nome")
    @Mapping(target = "setorId", source = "categoria.setor.id")
    @Mapping(target = "setorNome", source = "categoria.setor.nome")
    ChamadoResponse toResponse(Chamado entity);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "dataAbertura", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataFechamento", ignore = true)
    @Mapping(target = "solucao", ignore = true)
    @Mapping(target = "categoria", ignore = true)
    @Mapping(target = "solicitante", ignore = true)
    @Mapping(target = "tecnico", ignore = true)
    @Mapping(target = "interacoes", ignore = true)
    Chamado toEntity(AbrirChamadoRequest request);

    @Mapping(target = "categoriaId", source = "categoria.id")
    @Mapping(target = "categoriaNome", source = "categoria.nome")
    @Mapping(target = "solicitanteId", source = "solicitante.id")
    @Mapping(target = "solicitanteNome", source = "solicitante.nome")
    @Mapping(target = "tecnicoId", source = "tecnico.id")
    @Mapping(target = "tecnicoNome", source = "tecnico.nome")
    @Mapping(target = "setorId", source = "categoria.setor.id")
    @Mapping(target = "setorNome", source = "categoria.setor.nome")
    ChamadoResumoResponse resumo(Chamado entity);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "solucao", source = "solucao")
    void aplicarSolucao(ResolverChamadoRequest request, @MappingTarget Chamado entity);
}
