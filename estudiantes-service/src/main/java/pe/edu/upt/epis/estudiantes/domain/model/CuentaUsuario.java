package pe.edu.upt.epis.estudiantes.domain.model;

/** Datos de una cuenta del MS Usuarios que importan aquí: su rol y si puede entrar al sistema. */
public record CuentaUsuario(String username, String rol, boolean activo) {

    public static final String DOCENTE = "DOCENTE";
}
