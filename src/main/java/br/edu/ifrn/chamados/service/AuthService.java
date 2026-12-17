package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.api.ApiException;
import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.security.Contas;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final Contas contas;
    private final CadastroService cadastro;
    private final BCryptPasswordEncoder senhas;
    private final JwtEncoder encoder;

    @Value("${JWT_EXPIRATION_SECONDS}")
    private long duracao;

    public UsuarioResponse registrar(RegistroRequest r) {
        return cadastro.criarUsuario(new UsuarioRequest(r.nome(), r.email(), r.matricula(),
                TipoUsuario.SOLICITANTE, null, r.senha()));
    }

    public TokenResponse login(LoginRequest r) {
        try {
            var u = contas.loadUserByUsername(r.email());
            if (u.isEnabled() && senhas.matches(r.senha(), u.getSenha())) {
                Instant agora = Instant.now();
                Instant fim = agora.plusSeconds(duracao);
                var claims = JwtClaimsSet.builder().subject(u.getEmail()).issuedAt(agora).expiresAt(fim)
                        .claim("perfil", u.getTipo().name()).claim("uid", u.getId().toString()).build();
                var header = JwsHeader.with(MacAlgorithm.HS256).build();
                return new TokenResponse(encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue(), fim);
            }
        } catch (UsernameNotFoundException ignored) {
            // A resposta de login não revela se o e-mail existe.
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas");
    }
}
