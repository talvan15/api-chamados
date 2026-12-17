package br.edu.ifrn.chamados;

import br.edu.ifrn.chamados.api.ApiException;
import br.edu.ifrn.chamados.api.dto.*;
import br.edu.ifrn.chamados.model.TipoUsuario;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import br.edu.ifrn.chamados.service.AuthService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
class ChamadosApplicationTests {
    private final AuthService auth;
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder bcrypt;
    private final JwtDecoder decoder;

    @Autowired
    ChamadosApplicationTests(AuthService auth, UsuarioRepository usuarios, BCryptPasswordEncoder bcrypt, JwtDecoder decoder) {
        this.auth = auth;
        this.usuarios = usuarios;
        this.bcrypt = bcrypt;
        this.decoder = decoder;
    }

    @Test
    void registroPublicoUsaBcryptEEmiteJwtDeSolicitante() {
        var id = UUID.randomUUID().toString();
        var registro = new RegistroRequest("Aluno", id + "@example.org", id, UUID.randomUUID().toString());
        var resposta = auth.registrar(registro);
        assertThat(resposta.tipo()).isEqualTo(TipoUsuario.SOLICITANTE);
        var conta = usuarios.findById(resposta.id()).orElseThrow();
        assertThat(bcrypt.matches(registro.senha(), conta.getSenha())).isTrue();

        var login = auth.login(new LoginRequest(registro.email(), registro.senha()));
        var jwt = decoder.decode(login.token());
        assertThat(jwt.getSubject()).isEqualTo(registro.email());
        assertThat(jwt.getClaimAsString("perfil")).isEqualTo("SOLICITANTE");
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
        assertThat(jwt.getClaims()).doesNotContainKeys("senha", "password");

        assertThatThrownBy(() -> auth.registrar(registro)).isInstanceOfSatisfying(ApiException.class,
                e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        assertThatThrownBy(() -> auth.login(new LoginRequest(registro.email(), "incorreta")))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
