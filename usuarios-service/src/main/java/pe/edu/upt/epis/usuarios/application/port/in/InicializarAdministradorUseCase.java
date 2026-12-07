package pe.edu.upt.epis.usuarios.application.port.in;

import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.Optional;

/**
 * Primer acceso al sistema en producción, donde no se crean los usuarios de demostración: si no hay ningún
 * administrador activo, crea uno. Si ya lo hay, no cambia nada.
 */
public interface InicializarAdministradorUseCase {

    /** El administrador creado, o vacío si ya existía un administrador activo. */
    Optional<Usuario> asegurarAdministrador(String username, String password);
}
