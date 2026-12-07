package pe.edu.upt.epis.reportes.domain.model;

import java.util.List;

/**
 * Notas del estudiante en un curso. promedio es ponderado sobre lo ya evaluado y pesoEvaluado indica
 * qué porcentaje del curso tiene nota (100 = curso completamente evaluado).
 */
public record ReporteCurso(Long seccionId, String codigoCurso, String nombreCurso, String seccion, String periodo,
                           List<NotaDeReporte> notas, double promedio, double pesoEvaluado, String condicion) {
}
