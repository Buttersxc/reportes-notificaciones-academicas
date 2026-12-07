package pe.edu.upt.epis.notificaciones.domain.model;

import java.time.LocalDateTime;

/** Registro de cada intento de notificación (paso 6: historial y trazabilidad). */
public record HistorialEnvio(Long id, String codigoEstudiante, String curso, String evaluacion, double nota,
                             String mensaje, EstadoEnvio estado, String detalle, LocalDateTime fecha) {
}
