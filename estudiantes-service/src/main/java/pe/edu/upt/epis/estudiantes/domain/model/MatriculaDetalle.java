package pe.edu.upt.epis.estudiantes.domain.model;

/** Vista de una matrícula con estudiante, curso y sección (paso 2 y 3 del flujo de notificación). */
public record MatriculaDetalle(Long matriculaId, String codigoEstudiante, String nombreEstudiante,
                               Long seccionId, String codigoCurso, String nombreCurso,
                               String codigoSeccion, String periodo, String docente) {
}
