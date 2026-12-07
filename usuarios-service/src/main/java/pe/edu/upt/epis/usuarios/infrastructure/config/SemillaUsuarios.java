package pe.edu.upt.epis.usuarios.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.common.security.Rol;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase.CrearUsuarioComando;
import pe.edu.upt.epis.usuarios.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.usuarios.application.port.out.PasswordHasherPort;
import pe.edu.upt.epis.usuarios.application.port.out.TokenPort;
import pe.edu.upt.epis.usuarios.application.port.out.UsuarioRepositoryPort;
import pe.edu.upt.epis.usuarios.application.service.UsuarioService;

/**
 * Usuarios iniciales (uno por rol) para poder entrar al sistema la primera vez.
 * El estudiante 2021000001 lo crea la semilla del MS Estudiantes, que puede no haber arrancado todavía:
 * por eso aquí no se consulta ese servicio. Las demás reglas (contraseña, duplicados) sí se aplican.
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
@Order(1)
class SemillaUsuarios implements CommandLineRunner {

    private static final String SEMILLA = "semilla";

    private final UsuarioService usuarios;
    private final String password;

    SemillaUsuarios(UsuarioRepositoryPort repositorio, PasswordHasherPort hasher, TokenPort tokens,
                    AuditoriaPort auditoria, @Value("${app.seed.password}") String password) {
        this.usuarios = new UsuarioService(repositorio, hasher, tokens, auditoria, codigo -> true);
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (!usuarios.listar().isEmpty()) {
            return;
        }
        usuarios.crear(new CrearUsuarioComando("admin", password, Rol.ADMINISTRADOR, null, SEMILLA));
        usuarios.crear(new CrearUsuarioComando("docente", password, Rol.DOCENTE, null, SEMILLA));
        usuarios.crear(new CrearUsuarioComando("estudiante", password, Rol.ESTUDIANTE, "2021000001", SEMILLA));
    }
}
