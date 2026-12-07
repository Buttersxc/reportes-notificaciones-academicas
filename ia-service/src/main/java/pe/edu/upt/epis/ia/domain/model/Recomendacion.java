package pe.edu.upt.epis.ia.domain.model;

import java.time.LocalDateTime;

public record Recomendacion(Long id, String codigoEstudiante, String curso, String evaluacion, double nota,
                            double promedioCurso, String resumenDesempeno, String recomendacionEstudio,
                            String sugerenciaRefuerzo, String generadaPor, LocalDateTime fecha) {
}
