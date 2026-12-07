package pe.edu.upt.epis.reportes.infrastructure.adapter.out.client;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;
import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;

/** Modo por defecto (app.mensajeria=rest): llamada directa al MS Notificaciones Telegram. */
class NotificacionRestAdapter implements NotificacionPort {

    private final RestClient cliente;

    NotificacionRestAdapter(RestClient cliente) {
        this.cliente = cliente;
    }

    @Override
    public void notificarNota(NotaPublicadaEvento evento) {
        try {
            cliente.post().uri("/api/notificaciones/nota")
                    .contentType(MediaType.APPLICATION_JSON).body(evento)
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("No se pudo solicitar la notificación: " + e.getMessage(), e);
        }
    }
}
