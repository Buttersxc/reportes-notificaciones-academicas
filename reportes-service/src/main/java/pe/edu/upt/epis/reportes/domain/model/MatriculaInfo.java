package pe.edu.upt.epis.reportes.domain.model;

/** Matrícula del estudiante con curso y sección, tal como la expone el MS Estudiantes y Matrícula. */
public record MatriculaInfo(Long matriculaId, String codigoEstudiante, String nombreEstudiante,
                            Long seccionId, String codigoCurso, String nombreCurso,
                            String codigoSeccion, String periodo, String docente) {
}
