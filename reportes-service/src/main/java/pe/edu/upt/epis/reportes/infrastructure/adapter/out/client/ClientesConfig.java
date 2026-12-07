package pe.edu.upt.epis.reportes.infrastructure.adapter.out.client;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.common.client.ClienteHttp;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.reportes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;

/** Crea los adaptadores de salida hacia otros microservicios y hacia el broker (opcional). */
@Configuration
public class ClientesConfig {

    @Bean
    EstudiantesPort estudiantesPort(@Value("${app.clients.estudiantes-url}") String url, JwtService jwt,
                                    @Value("${spring.application.name}") String nombre) {
        return new EstudiantesRestAdapter(ClienteHttp.crear(url, jwt, nombre, 5));
    }

    @Bean
    AuditoriaPort auditoriaPort(@Value("${app.clients.auditoria-url}") String url, JwtService jwt,
                                @Value("${spring.application.name}") String nombre) {
        return new AuditoriaRestAdapter(new AuditoriaClient(url, jwt, nombre));
    }

    /** Un único adaptador de notificación: llamada REST directa (por defecto) o evento en RabbitMQ. */
    @Bean
    NotificacionPort notificacionPort(@Value("${app.mensajeria:rest}") String mensajeria,
                                      @Value("${app.clients.notificaciones-url}") String url, JwtService jwt,
                                      @Value("${spring.application.name}") String nombre,
                                      ObjectProvider<RabbitTemplate> rabbit) {
        return switch (mensajeria) {
            case "rest" -> new NotificacionRestAdapter(ClienteHttp.crear(url, jwt, nombre, 5));
            case "rabbitmq" -> new NotificacionRabbitAdapter(rabbit.getObject());
            default -> throw new IllegalStateException("MENSAJERIA debe ser rest o rabbitmq, no '" + mensajeria + "'");
        };
    }

    @Bean
    @ConditionalOnProperty(name = "app.mensajeria", havingValue = "rabbitmq")
    MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    @ConditionalOnProperty(name = "app.mensajeria", havingValue = "rabbitmq")
    TopicExchange academicoExchange() {
        return new TopicExchange(NotificacionRabbitAdapter.EXCHANGE);
    }
}
