package pe.edu.upt.epis.usuarios.application.port.in;

import pe.edu.upt.epis.common.security.Rol;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.List;

/** Gestión de cuentas que hace el Administrador. actor es quien hace el cambio (queda en la auditoría). */
public interface GestionarUsuariosUseCase {

    Usuario crear(CrearUsuarioComando comando);

    List<Usuario> listar();

    /** La usa el MS Estudiantes para comprobar que el docente de una sección existe, es DOCENTE y está activo. */
    Usuario buscarPorUsername(String username);

    /** Cambia el rol y el código de estudiante; el username no se edita. */
    Usuario actualizar(Long id, ActualizarUsuarioComando comando);

    Usuario cambiarEstado(Long id, boolean activo, String actor);

    void eliminar(Long id, String actor);

    /** El Administrador fija una contraseña nueva sin conocer la anterior. */
    void restablecerPassword(Long id, String nuevaPassword, String actor);

    record CrearUsuarioComando(String username, String password, Rol rol, String codigoEstudiante, String actor) {
    }

    record ActualizarUsuarioComando(Rol rol, String codigoEstudiante, String actor) {
    }
}
