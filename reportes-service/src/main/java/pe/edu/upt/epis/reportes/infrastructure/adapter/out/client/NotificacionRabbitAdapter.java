package pe.edu.upt.epis.reportes.infrastructure.adapter.out.client;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;
import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;

/** Modo asíncrono (app.mensajeria=rabbitmq): publica el evento en el broker. */
class NotificacionRabbitAdapter implements NotificacionPort {

    static final String EXCHANGE = "academico.eventos";
    static final String ROUTING_KEY = "nota.publicada";

    private final RabbitTemplate rabbit;

    NotificacionRabbitAdapter(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Override
    public void notificarNota(NotaPublicadaEvento evento) {
        try {
            rabbit.convertAndSend(EXCHANGE, ROUTING_KEY, evento);
        } catch (AmqpException e) {
            throw new ServicioNoDisponibleException("No se pudo publicar el evento en RabbitMQ", e);
        }
    }
}
