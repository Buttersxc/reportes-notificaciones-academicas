package pe.edu.upt.epis.notificaciones.application.port.out;

/** Consulta al MS Estudiantes y Matrícula. Si no responde lanza ServicioNoDisponibleException. */
public interface EstudiantesPort {

    boolean existeEstudiante(String codigo);
}
