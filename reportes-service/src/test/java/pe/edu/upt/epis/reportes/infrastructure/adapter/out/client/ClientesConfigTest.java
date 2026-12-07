package pe.edu.upt.epis.reportes.infrastructure.adapter.out.client;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** MENSAJERIA elige el único adaptador de notificación: llamada REST (por defecto) o evento en RabbitMQ. */
class ClientesConfigTest {

    private final ClientesConfig config = new ClientesConfig();
    private final JwtService jwt = new JwtService("clave-de-pruebas-de-reportes-de-32-bytes", 5);
    @SuppressWarnings("unchecked")
    private final ObjectProvider<RabbitTemplate> rabbit = mock(ObjectProvider.class);

    private NotificacionPort crear(String mensajeria) {
        return config.notificacionPort(mensajeria, "http://localhost:8084", jwt, "reportes-service", rabbit);
    }

    @Test
    void restLlamaDirectoAlMsNotificacionesSinUsarElBroker() {
        assertInstanceOf(NotificacionRestAdapter.class, crear("rest"));
        verifyNoInteractions(rabbit);
    }

    @Test
    void rabbitmqPublicaElEventoEnElBroker() {
        when(rabbit.getObject()).thenReturn(mock(RabbitTemplate.class));
        assertInstanceOf(NotificacionRabbitAdapter.class, crear("rabbitmq"));
        verify(rabbit).getObject();
    }

    @Test
    void otroValorDetieneElArranqueConUnMensajeClaro() {
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> crear("kafka"));
        assertTrue(e.getMessage().contains("rest o rabbitmq"), e.getMessage());
    }
}
