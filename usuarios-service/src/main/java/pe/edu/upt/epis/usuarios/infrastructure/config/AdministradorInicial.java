package pe.edu.upt.epis.usuarios.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.usuarios.application.port.in.InicializarAdministradorUseCase;

/**
 * Administrador inicial para producción (ADMIN_USERNAME / ADMIN_PASSWORD), donde la semilla de demostración está
 * apagada. Solo actúa si ADMIN_PASSWORD tiene valor y no hay ningún administrador activo; en los arranques
 * siguientes no hace nada. Corre después de la semilla para no impedir que esta cree los usuarios de demostración.
 * Si la contraseña no cumple la política, el servicio no arranca y el log dice por qué.
 */
@Component
@Order(2)
class AdministradorInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    private final InicializarAdministradorUseCase inicializar;
    private final String usuario;
    private final String password;

    AdministradorInicial(InicializarAdministradorUseCase inicializar,
                         @Value("${app.admin-inicial.usuario:admin}") String usuario,
                         @Value("${app.admin-inicial.password:}") String password) {
        this.inicializar = inicializar;
        this.usuario = usuario;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (password == null || password.isEmpty()) {
            return;
        }
        try {
            inicializar.asegurarAdministrador(usuario, password).ifPresentOrElse(
                    creado -> log.info("Administrador inicial '{}' creado", creado.username()),
                    () -> log.info("Ya existe un administrador activo: ADMIN_PASSWORD no se usa y puede quitarse"));
        } catch (ReglaNegocioException e) {
            throw new IllegalStateException("No se pudo crear el administrador inicial (ADMIN_USERNAME / ADMIN_PASSWORD): "
                    + e.getMessage(), e);
        }
    }
}
