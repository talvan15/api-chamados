package br.edu.ifrn.chamados.service;

import br.edu.ifrn.chamados.model.*;
import br.edu.ifrn.chamados.repository.UsuarioRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class SeedUsuarios implements CommandLineRunner {
    private final UsuarioRepository usuarios;
    private final BCryptPasswordEncoder senhas;

    @Value("${ADMIN_EMAIL}")
    private String email;
    @Value("${ADMIN_PASSWORD}")
    private String senha;
    @Value("${DEMO_PASSWORD}")
    private String demo;

    @Override
    @Transactional
    public void run(String... args) {
        for (var u : usuarios.findBySenha("!")) {
            // Contas legadas fora das demonstrações não recebem uma senha pública.
            boolean exemplo = switch (u.getMatricula()) {
                case "DEMO-SOL-001" -> u.getEmail().equals("solicitante@ifrn.edu.br");
                case "DEMO-SOL-002" -> u.getEmail().equals("aluno@ifrn.edu.br");
                case "DEMO-TEC-001" -> u.getEmail().equals("tecnico.cotic@ifrn.edu.br");
                case "DEMO-TEC-002" -> u.getEmail().equals("tecnico.manut@ifrn.edu.br");
                default -> false;
            };
            u.setSenha(senhas.encode(exemplo ? demo : UUID.randomUUID().toString()));
        }
        if (!usuarios.existsByTipo(TipoUsuario.ADMIN)) {
            var admin = new Usuario("Administrador", email, "ADMIN-001", TipoUsuario.ADMIN, null);
            admin.setSenha(senhas.encode(senha));
            usuarios.save(admin);
        }
    }
}
