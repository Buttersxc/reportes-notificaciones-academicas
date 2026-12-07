package pe.edu.upt.epis.reportes.domain.model;

/** Sección tal como la expone el MS Estudiantes y Matrícula; docente es el username del docente a cargo. */
public record SeccionInfo(Long id, Long cursoId, String codigo, String periodo, String docente) {
}
