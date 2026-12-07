package pe.edu.upt.epis.notificaciones.domain.model;

import java.util.Map;

/** Totales para el panel del administrador: vínculos de Telegram y envíos por estado. */
public record ResumenNotificaciones(long vinculos, long vinculosActivos, long envios,
                                    Map<EstadoEnvio, Long> enviosPorEstado) {
}
