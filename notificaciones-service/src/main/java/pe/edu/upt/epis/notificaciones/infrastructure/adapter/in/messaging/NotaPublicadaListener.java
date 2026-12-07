package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.notificaciones.application.port.in.NotificarNotaUseCase;
import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;

@Component
@ConditionalOnProperty(name = "app.mensajeria", havingValue = "rabbitmq")
class NotaPublicadaListener {

    private final NotificarNotaUseCase notificar;

    NotaPublicadaListener(NotificarNotaUseCase notificar) {
        this.notificar = notificar;
    }

    @RabbitListener(queues = RabbitConfig.COLA)
    void alRecibir(NotaPublicadaEvento evento) {
        notificar.notificar(evento, "rabbitmq");
    }
}
