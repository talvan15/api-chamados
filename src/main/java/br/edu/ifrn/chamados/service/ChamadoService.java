package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.api.ApiException;
import br.edu.ifrn.chamados.mapper.*;
import br.edu.ifrn.chamados.security.Contas;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import br.edu.ifrn.chamados.api.PageSupport;
import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.*;
import br.edu.ifrn.chamados.repository.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class ChamadoService {
    private final ChamadoRepository chamados;
    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final InteracaoRepository interacoes;

    private final ChamadoMapper chamadoMapper;
    private final InteracaoMapper interacaoMapper;


    private <T> T req(Optional<T> o, String n) {
        return o.orElseThrow(() -> ApiException.naoEncontrado(n + " não encontrado(a)."));
    }

    private static Specification<Chamado> filtros(StatusChamado status, Prioridade prioridade, Long setorId, Long categoriaId, Long solicitanteId, Long tecnicoId, LocalDate inicio, LocalDate fim) {
        return (r, q, b) -> {
            var p = b.conjunction();
            if (status != null) p = b.and(p, b.equal(r.get("status"), status));
            if (prioridade != null) p = b.and(p, b.equal(r.get("prioridade"), prioridade));
            if (setorId != null) p = b.and(p, b.equal(r.get("categoria").get("setor").get("id"), setorId));
            if (categoriaId != null) p = b.and(p, b.equal(r.get("categoria").get("id"), categoriaId));
            if (solicitanteId != null) p = b.and(p, b.equal(r.get("solicitante").get("id"), solicitanteId));
            if (tecnicoId != null) p = b.and(p, b.equal(r.get("tecnico").get("id"), tecnicoId));
            if (inicio != null) p = b.and(p, b.greaterThanOrEqualTo(r.get("dataAbertura"), inicio.atStartOfDay()));
            if (fim != null) p = b.and(p, b.lessThan(r.get("dataAbertura"), fim.plusDays(1).atStartOfDay()));
            return p;
        };
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResumoResponse> listar(StatusChamado status, Prioridade prioridade, Long setorId, Long categoriaId, Long solicitanteId, Long tecnicoId, LocalDate inicio, LocalDate fim, Pageable pageable) {
        if (inicio != null && fim != null && inicio.isAfter(fim))
            throw new ApiException(HttpStatus.BAD_REQUEST, "dataInicio deve ser anterior ou igual a dataFim.");
        return chamados.findAll(escopo().and(filtros(status, prioridade, setorId, categoriaId, solicitanteId, tecnicoId, inicio, fim)), PageSupport.cap(pageable)).map(chamadoMapper::resumo);
    }

    @Transactional(readOnly = true)
    public ChamadoResponse obter(Long id) {
        var c = req(chamados.findById(id), "Chamado");
        verificarAcesso(c);
        return chamadoMapper.toResponse(c);
    }

    private Specification<Chamado> escopo() {
        var u = Contas.atual();
        return (r, q, b) -> switch (u.getTipo()) {
            case ADMIN -> b.conjunction();
            case SOLICITANTE -> b.equal(r.get("solicitante").get("id"), u.getId());
            case TECNICO -> b.equal(r.get("categoria").get("setor").get("id"), u.getSetor().getId());
        };
    }

    private void negar() {
        throw new ApiException(HttpStatus.FORBIDDEN, "Sem permissão para este chamado.");
    }

    private void verificarAcesso(Chamado c) {
        var u = Contas.atual();
        if (u.getTipo() == TipoUsuario.SOLICITANTE && !c.getSolicitante().getId().equals(u.getId())) negar();
        if (u.getTipo() == TipoUsuario.TECNICO &&
                !c.getCategoria().getSetor().getId().equals(u.getSetor().getId())) negar();
    }

    private Chamado paraAtualizar(Long id) {
        var c = req(chamados.buscarParaAtualizar(id), "Chamado");
        verificarAcesso(c);
        return c;
    }

    @PreAuthorize("hasRole('SOLICITANTE')")
    public ChamadoResponse abrir(AbrirChamadoRequest r) {
        var solicitante = Contas.atual();
        if (solicitante.getTipo() != TipoUsuario.SOLICITANTE)
            throw ApiException.conflito("Apenas usuário SOLICITANTE pode abrir chamado.");
        var categoria = req(categorias.findById(r.categoriaId()), "Categoria");
        var c = chamadoMapper.toEntity(r);
        c.setSolicitante(solicitante);
        c.setCategoria(categoria);
        c.setPrioridade(r.prioridade() == null ? Prioridade.MEDIA : r.prioridade());
        c.setStatus(StatusChamado.ABERTO);
        return chamadoMapper.toResponse(chamados.save(c));
    }

    @Transactional(readOnly = true)
    public Page<ChamadoResumoResponse> doUsuario(Long usuarioId, StatusChamado status, Pageable p) {
        var atual = Contas.atual();
        if (atual.getTipo() != TipoUsuario.ADMIN && !atual.getId().equals(usuarioId)) negar();
        var u = req(usuarios.findById(usuarioId), "Usuário");
        Specification<Chamado> base = (r, q, b) -> {
            var by = u.getTipo() == TipoUsuario.SOLICITANTE ? b.equal(r.get("solicitante").get("id"), usuarioId) : b.equal(r.get("tecnico").get("id"), usuarioId);
            return status == null ? by : b.and(by, b.equal(r.get("status"), status));
        };
        return chamados.findAll(base.and(escopo()), PageSupport.cap(p)).map(chamadoMapper::resumo);
    }

    public ChamadoResponse assumir(Long chamadoId) {
        var c = paraAtualizar(chamadoId);
        var t = Contas.atual();
        if (t.getTipo() != TipoUsuario.TECNICO) throw ApiException.conflito("O usuário informado não é técnico.");
        if (c.getStatus() != StatusChamado.ABERTO)
            throw ApiException.conflito("Somente chamados ABERTO podem ser assumidos.");
        c.setTecnico(t);
        c.setStatus(StatusChamado.EM_ATENDIMENTO);
        return chamadoMapper.toResponse(c);
    }

    public ChamadoResponse resolver(Long chamadoId, ResolverChamadoRequest r) {
        var c = paraAtualizar(chamadoId);
        var t = Contas.atual();
        if (c.getStatus() != StatusChamado.EM_ATENDIMENTO)
            throw ApiException.conflito("Somente chamados EM_ATENDIMENTO podem ser resolvidos.");
        if (t.getTipo() != TipoUsuario.TECNICO || c.getTecnico() == null || !c.getTecnico().getId().equals(t.getId()))
            negar();
        chamadoMapper.aplicarSolucao(r, c);
        c.setStatus(StatusChamado.RESOLVIDO);
        c.setDataFechamento(java.time.LocalDateTime.now());
        return chamadoMapper.toResponse(c);
    }

    public ChamadoResponse cancelar(Long chamadoId) {
        var c = paraAtualizar(chamadoId);
        if (c.getStatus() != StatusChamado.ABERTO)
            throw ApiException.conflito("Somente chamados ABERTO podem ser cancelados.");
        c.setStatus(StatusChamado.CANCELADO);
        c.setDataFechamento(java.time.LocalDateTime.now());
        return chamadoMapper.toResponse(c);
    }

    public InteracaoResponse interagir(Long chamadoId, InteracaoRequest r) {
        var c = paraAtualizar(chamadoId);
        var autor = Contas.atual();
        if (c.getStatus() == StatusChamado.RESOLVIDO || c.getStatus() == StatusChamado.CANCELADO)
            throw ApiException.conflito("Chamado encerrado não aceita novas interações.");
        boolean solicitante = autor.getTipo() == TipoUsuario.SOLICITANTE && c.getSolicitante().getId().equals(autor.getId());
        boolean tecnico = autor.getTipo() == TipoUsuario.TECNICO && c.getTecnico() != null && c.getTecnico().getId().equals(autor.getId());
        if (!solicitante && !tecnico)
            negar();
        var i = interacaoMapper.toEntity(r);
        i.setAutor(autor);
        i.setChamado(c);
        return interacaoMapper.toResponse(interacoes.save(i));
    }
}
