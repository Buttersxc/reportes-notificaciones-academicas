package pe.edu.upt.epis.reportes.domain.model;

/**
 * Totales de notas para el panel del administrador. aprobatorias cuenta las notas de 11 o más (escala vigesimal);
 * estudiantes, cuántos estudiantes distintos tienen al menos una nota.
 */
public record ResumenNotas(long evaluaciones, long notas, long corregidas, long aprobatorias, long desaprobatorias,
                           long estudiantes) {
}
