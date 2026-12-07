package pe.edu.upt.epis.auditoria.domain.model;

import java.time.LocalDateTime;

/** Huella de una acción relevante del sistema (trazabilidad de todo el flujo). */
public record RegistroAuditoria(Long id, String servicio, String accion, String usuario, String detalle,
                                LocalDateTime fecha) {
}
