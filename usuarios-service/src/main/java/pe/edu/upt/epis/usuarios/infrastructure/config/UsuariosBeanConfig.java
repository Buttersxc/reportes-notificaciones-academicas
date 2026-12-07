package pe.edu.upt.epis.usuarios.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.common.client.ClienteHttp;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.usuarios.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.usuarios.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.usuarios.application.port.out.PasswordHasherPort;
import pe.edu.upt.epis.usuarios.application.port.out.TokenPort;
import pe.edu.upt.epis.usuarios.application.port.out.UsuarioRepositoryPort;
import pe.edu.upt.epis.usuarios.application.service.UsuarioService;
import pe.edu.upt.epis.usuarios.infrastructure.adapter.out.client.EstudiantesRestAdapter;

/** Ensambla el núcleo de aplicación (puro) con sus adaptadores. */
@Configuration
class UsuariosBeanConfig {

    @Bean
    UsuarioService usuarioService(UsuarioRepositoryPort repositorio, PasswordHasherPort hasher,
                                  TokenPort tokens, AuditoriaPort auditoria, EstudiantesPort estudiantes) {
        return new UsuarioService(repositorio, hasher, tokens, auditoria, estudiantes);
    }

    @Bean
    EstudiantesPort estudiantesPort(@Value("${app.clients.estudiantes-url}") String url, JwtService jwt,
                                    @Value("${spring.application.name}") String nombre) {
        return new EstudiantesRestAdapter(ClienteHttp.crear(url, jwt, nombre, 5));
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuditoriaClient auditoriaClient(@Value("${app.clients.auditoria-url}") String url, JwtService jwt,
                                    @Value("${spring.application.name}") String nombre) {
        return new AuditoriaClient(url, jwt, nombre);
    }
}
