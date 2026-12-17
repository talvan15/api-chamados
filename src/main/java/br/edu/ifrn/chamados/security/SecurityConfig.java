package br.edu.ifrn.chamados.security;

import br.edu.ifrn.chamados.api.ErroApi;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.http.HttpMethod.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecretKey chave(@Value("${JWT_SECRET}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET exige ao menos 32 bytes");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder encoder(SecretKey chave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave));
    }

    @Bean
    JwtDecoder decoder(SecretKey chave) {
        return NimbusJwtDecoder.withSecretKey(chave).build();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, JwtDecoder decoder, Contas contas, ObjectMapper json) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new JwtFilter(decoder, contas), UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((r, res, ex) -> erro(json, r, res, 401, "Autenticação necessária"))
                        .accessDeniedHandler((r, res, ex) -> erro(json, r, res, 403, "Acesso negado")))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(POST, "/auth/registrar", "/auth/login").permitAll()
                        .requestMatchers(GET, "/setores/**", "/categorias/**", "/chamados/**", "/usuarios/*/chamados").authenticated()
                        .requestMatchers("/setores/**", "/categorias/**", "/usuarios/**").hasRole("ADMIN")
                        .requestMatchers(POST, "/chamados").hasRole("SOLICITANTE")
                        .requestMatchers(PATCH, "/chamados/*/cancelar").hasRole("SOLICITANTE")
                        .requestMatchers(PATCH, "/chamados/*/assumir", "/chamados/*/resolver").hasRole("TECNICO")
                        .requestMatchers(POST, "/chamados/*/interacoes").hasAnyRole("TECNICO", "SOLICITANTE")
                        .anyRequest().authenticated())
                .build();
    }

    private void erro(ObjectMapper json, HttpServletRequest req, HttpServletResponse res,
                      int status, String mensagem) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        json.writeValue(res.getOutputStream(), new ErroApi(Instant.now(), status, mensagem, req.getRequestURI()));
    }
}
