package br.edu.ifrn.chamados.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.filter.OncePerRequestFilter;

@RequiredArgsConstructor
class JwtFilter extends OncePerRequestFilter {
    private final JwtDecoder decoder;
    private final Contas contas;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ") && header.length() > 7) {
            try {
                Jwt jwt = decoder.decode(header.substring(7));
                var usuario = contas.loadUserByUsername(jwt.getSubject());
                if (usuario.isEnabled() && usuario.getTipo().name().equals(jwt.getClaimAsString("perfil"))
                        && usuario.getId().toString().equals(jwt.getClaimAsString("uid"))
                        && jwt.getExpiresAt() != null && jwt.getExpiresAt().isAfter(java.time.Instant.now())) {
                    var auth = UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities());
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (JwtException | UsernameNotFoundException | IllegalArgumentException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
