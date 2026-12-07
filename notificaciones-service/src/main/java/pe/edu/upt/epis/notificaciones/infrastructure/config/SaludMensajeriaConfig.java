package pe.edu.upt.epis.notificaciones.infrastructure.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.actuate.health.Status;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Con app.mensajeria=rest RabbitMQ no se usa, pero la librería AMQP sigue en el classpath y Spring Boot
 * añadiría su chequeo de salud: sin broker, /actuator/health respondería DOWN (503) aunque el servicio funcione.
 * Este bean reemplaza ese chequeo (mismo nombre) por uno informativo que no afecta el estado general.
 * Con app.mensajeria=rabbitmq no se crea y vuelve el chequeo real de la conexión con el broker.
 */
@Configuration
@ConditionalOnProperty(name = "app.mensajeria", havingValue = "rest", matchIfMissing = true)
class SaludMensajeriaConfig {

    @Bean(name = "rabbitHealthContributor")
    HealthIndicator rabbitHealthContributor() {
        return () -> Health.status(Status.UNKNOWN)
                .withDetail("mensajeria", "rest")
                .withDetail("detalle", "RabbitMQ no se usa en este modo")
                .build();
    }
}
