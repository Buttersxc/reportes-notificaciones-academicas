package pe.edu.upt.epis.ia.domain.model;

import java.util.Map;

/** Totales para el panel del administrador: recomendaciones generadas y por quién (IA o reglas de respaldo). */
public record ResumenRecomendaciones(long total, Map<String, Long> porOrigen) {
}
