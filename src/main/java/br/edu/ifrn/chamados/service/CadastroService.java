package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.api.ApiException;
import br.edu.ifrn.chamados.mapper.*;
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

import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class CadastroService {
    private final SetorRepository setores;
    private final CategoriaRepository categorias;
    private final UsuarioRepository usuarios;
    private final ChamadoRepository chamados;

    private final org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder senhas;
    private final SetorMapper setorMapper;
    private final CategoriaMapper categoriaMapper;
    private final UsuarioMapper usuarioMapper;


    private <T> T require(Optional<T> o, String what) {
        return o.orElseThrow(() -> ApiException.naoEncontrado(what + " não encontrado(a)."));
    }

    private static Specification<Setor> setorNome(String nome) {
        return (r, q, b) -> nome == null || nome.isBlank() ? null : b.like(b.lower(r.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    private static Specification<Categoria> categoriaFiltros(String nome, Long setorId) {
        return (r, q, b) -> {
            var p = b.conjunction();
            if (nome != null && !nome.isBlank())
                p = b.and(p, b.like(b.lower(r.get("nome")), "%" + nome.toLowerCase() + "%"));
            if (setorId != null) p = b.and(p, b.equal(r.get("setor").get("id"), setorId));
            return p;
        };
    }

    private static Specification<Usuario> usuarioFiltros(String nome, TipoUsuario tipo, Long setorId) {
        return (r, q, b) -> {
            var p = b.conjunction();
            if (nome != null && !nome.isBlank())
                p = b.and(p, b.like(b.lower(r.get("nome")), "%" + nome.toLowerCase() + "%"));
            if (tipo != null) p = b.and(p, b.equal(r.get("tipo"), tipo));
            if (setorId != null) p = b.and(p, b.equal(r.get("setor").get("id"), setorId));
            return p;
        };
    }

    @Transactional(readOnly = true)
    public Page<SetorResponse> listarSetores(String nome, Pageable p) {
        return setores.findAll(setorNome(nome), PageSupport.cap(p)).map(setorMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public SetorResponse setor(Long id) {
        return setorMapper.toResponse(require(setores.findById(id), "Setor"));
    }

    public SetorResponse criarSetor(SetorRequest r) {
        if (setores.existsBySiglaIgnoreCase(r.sigla())) throw ApiException.conflito("Já existe setor com esta sigla.");
        return setorMapper.toResponse(setores.save(setorMapper.toEntity(r)));
    }

    public SetorResponse atualizarSetor(Long id, SetorRequest r) {
        var s = require(setores.findById(id), "Setor");
        if (!s.getSigla().equalsIgnoreCase(r.sigla()) && setores.existsBySiglaIgnoreCase(r.sigla()))
            throw ApiException.conflito("Já existe setor com esta sigla.");
        setorMapper.atualizar(r, s);
        return setorMapper.toResponse(s);
    }

    public void excluirSetor(Long id) {
        var s = require(setores.findById(id), "Setor");
        if (categorias.existsBySetorId(id) || usuarios.existsBySetorId(id))
            throw ApiException.conflito("Remova primeiro as categorias e técnicos vinculados ao setor.");
        setores.delete(s);
    }

    @Transactional(readOnly = true)
    public Page<CategoriaResponse> listarCategorias(String nome, Long setorId, Pageable p) {
        return categorias.findAll(categoriaFiltros(nome, setorId), PageSupport.cap(p)).map(categoriaMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public CategoriaResponse categoria(Long id) {
        return categoriaMapper.toResponse(require(categorias.findById(id), "Categoria"));
    }

    @Transactional(readOnly = true)
    public Page<CategoriaResponse> categoriasDoSetor(Long id, Pageable p) {
        if (!setores.existsById(id)) throw ApiException.naoEncontrado("Setor não encontrado.");
        return listarCategorias(null, id, p);
    }

    public CategoriaResponse criarCategoria(CategoriaRequest r) {
        var s = require(setores.findById(r.setorId()), "Setor");
        var categoria = categoriaMapper.toEntity(r);
        categoria.setSetor(s);
        return categoriaMapper.toResponse(categorias.save(categoria));
    }

    public CategoriaResponse atualizarCategoria(Long id, CategoriaRequest r) {
        var c = require(categorias.findById(id), "Categoria");
        if (!c.getSetor().getId().equals(r.setorId()) && chamados.existsByCategoriaId(id))
            throw ApiException.conflito("Categoria com chamados não pode mudar de setor.");
        categoriaMapper.atualizar(r, c);
        c.setSetor(require(setores.findById(r.setorId()), "Setor"));
        return categoriaMapper.toResponse(c);
    }

    public void excluirCategoria(Long id) {
        var c = require(categorias.findById(id), "Categoria");
        if (chamados.existsByCategoriaId(id))
            throw ApiException.conflito("Não é permitido excluir categoria com chamados vinculados.");
        categorias.delete(c);
    }

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listarUsuarios(String nome, TipoUsuario tipo, Long setorId, Pageable p) {
        return usuarios.findAll(usuarioFiltros(nome, tipo, setorId), PageSupport.cap(p)).map(usuarioMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse usuario(Long id) {
        return usuarioMapper.toResponse(require(usuarios.findById(id), "Usuário"));
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse criarTecnico(UsuarioRequest r) {
        validarTecnico(r);
        return criarUsuario(new UsuarioRequest(r.nome(), r.email(), r.matricula(),
                TipoUsuario.TECNICO, r.setorId(), r.senha()));
    }

    private void validarTecnico(UsuarioRequest r) {
        if (r.setorId() == null || (r.tipo() != null && r.tipo() != TipoUsuario.TECNICO))
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe um técnico com setor.");
    }

    public UsuarioResponse criarUsuario(UsuarioRequest r) {
        if (usuarios.existsByEmailIgnoreCase(r.email()))
            throw ApiException.conflito("Já existe usuário com este e-mail.");
        if (usuarios.existsByMatriculaIgnoreCase(r.matricula()))
            throw ApiException.conflito("Já existe usuário com esta matrícula.");
        var u = usuarioMapper.toEntity(r);
        if (r.setorId() != null) u.setSetor(require(setores.findById(r.setorId()), "Setor"));
        u.setSenha(codificar(r.senha()));
        return usuarioMapper.toResponse(usuarios.save(u));
    }

    public UsuarioResponse atualizarUsuario(Long id, UsuarioRequest r) {
        validarTecnico(r);
        var u = tecnico(id);
        if (!u.getEmail().equalsIgnoreCase(r.email()) && usuarios.existsByEmailIgnoreCase(r.email()))
            throw ApiException.conflito("Já existe usuário com este e-mail.");
        if (!u.getMatricula().equalsIgnoreCase(r.matricula()) && usuarios.existsByMatriculaIgnoreCase(r.matricula()))
            throw ApiException.conflito("Já existe usuário com esta matrícula.");
        if (!u.getSetor().getId().equals(r.setorId())) verificarAtendimentos(id);
        usuarioMapper.atualizar(r, u);
        u.setSetor(require(setores.findById(r.setorId()), "Setor"));
        if (r.senha() != null) u.setSenha(codificar(r.senha()));
        return usuarioMapper.toResponse(u);
    }

    private String codificar(String senha) {
        if (senha == null || senha.isBlank() || senha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Informe uma senha válida de até 72 bytes.");
        return senhas.encode(senha);
    }

    private Usuario tecnico(Long id) {
        var u = require(usuarios.findById(id), "Usuário");
        if (u.getTipo() != TipoUsuario.TECNICO)
            throw new ApiException(HttpStatus.FORBIDDEN, "Somente técnicos podem ser administrados.");
        return u;
    }

    private void verificarAtendimentos(Long id) {
        if (chamados.existsByTecnicoIdAndStatus(id, StatusChamado.EM_ATENDIMENTO))
            throw ApiException.conflito("O técnico possui atendimento em andamento.");
    }

    @PreAuthorize("hasRole('ADMIN')")
    public UsuarioResponse desativar(Long id) {
        var u = tecnico(id);
        verificarAtendimentos(id);
        u.setAtivo(false);
        return usuarioMapper.toResponse(u);
    }
}
