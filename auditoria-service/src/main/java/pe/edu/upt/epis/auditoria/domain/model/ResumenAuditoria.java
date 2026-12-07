package pe.edu.upt.epis.auditoria.domain.model;

import java.util.Map;

/** Totales para el panel del administrador: eventos registrados, los de las últimas 24 h y por servicio. */
public record ResumenAuditoria(long total, long ultimas24h, Map<String, Long> porServicio) {
}
