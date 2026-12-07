package pe.edu.upt.epis.common.security;

/**
 * Roles del sistema (imagen: Estudiante, Docente, Administrador).
 * SERVICIO es un rol interno, solo para llamadas entre microservicios; nunca se asigna a un usuario.
 */
public enum Rol {
    ESTUDIANTE,
    DOCENTE,
    ADMINISTRADOR,
    SERVICIO
}
