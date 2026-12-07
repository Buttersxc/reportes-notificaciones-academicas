package pe.edu.upt.epis.reportes.domain.model;

import java.util.List;

public record ReporteEstudiante(String codigoEstudiante, String nombreEstudiante, List<ReporteCurso> cursos,
                                double promedioGeneral) {
}
