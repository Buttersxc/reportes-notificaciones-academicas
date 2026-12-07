package pe.edu.upt.epis.reportes.application.port.out;

import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;

/** Entrega el evento al MS Notificaciones Telegram (directo por REST o asíncrono por RabbitMQ). */
public interface NotificacionPort {

    void notificarNota(NotaPublicadaEvento evento);
}
