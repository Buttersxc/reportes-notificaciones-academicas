package pe.edu.upt.epis.notificaciones.application.port.in;

import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;

public interface NotificarNotaUseCase {

    /** Pasos 4 a 6 del flujo: recomendación con IA, envío por Telegram y registro del historial. */
    HistorialEnvio notificar(NotaPublicadaEvento evento, String usuario);
}
