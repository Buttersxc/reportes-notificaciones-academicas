package pe.edu.upt.epis.reportes.domain.model;

import java.time.LocalDateTime;

/** Línea del reporte del estudiante: una nota con el peso de su evaluación (null si es una nota antigua sin evaluación). */
public record NotaDeReporte(Long id, Long evaluacionId, String evaluacion, Double peso, double valor,
                            LocalDateTime fecha, boolean corregida) {
}
