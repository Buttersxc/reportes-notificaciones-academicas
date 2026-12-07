package pe.edu.upt.epis.usuarios.domain.model;

import pe.edu.upt.epis.common.security.Rol;

/**
 * Usuario del sistema. El hash de la contraseña nunca sale por la API.
 * El username no cambia: secciones, notas y auditoría lo usan para identificar a la persona.
 */
public record Usuario(Long id, String username, String passwordHash, Rol rol, String codigoEstudiante, boolean activo) {

    public Usuario conActivo(boolean nuevoEstado) {
        return new Usuario(id, username, passwordHash, rol, codigoEstudiante, nuevoEstado);
    }

    public Usuario conRol(Rol nuevoRol, String nuevoCodigo) {
        return new Usuario(id, username, passwordHash, nuevoRol, nuevoCodigo, activo);
    }

    public Usuario conPasswordHash(String nuevoHash) {
        return new Usuario(id, username, nuevoHash, rol, codigoEstudiante, activo);
    }

    public boolean esAdministradorActivo() {
        return activo && rol == Rol.ADMINISTRADOR;
    }
}
