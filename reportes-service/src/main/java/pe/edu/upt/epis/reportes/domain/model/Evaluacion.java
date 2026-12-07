package pe.edu.upt.epis.reportes.domain.model;

import java.time.LocalDate;

/**
 * Evaluación de una sección (examen parcial, práctica, proyecto...) con su peso en el promedio del curso.
 * La fecha es opcional. Los pesos de una sección suman como máximo 100 %.
 */
public record Evaluacion(Long id, Long seccionId, String nombre, double peso, LocalDate fecha, String creadaPor) {
}
