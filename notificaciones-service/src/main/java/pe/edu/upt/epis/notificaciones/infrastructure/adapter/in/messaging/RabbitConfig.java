package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cola y enlace del evento nota.publicada; solo si app.mensajeria=rabbitmq. */
@Configuration
@ConditionalOnProperty(name = "app.mensajeria", havingValue = "rabbitmq")
class RabbitConfig {

    static final String COLA = "notificaciones.nota";

    @Bean
    MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    TopicExchange academicoExchange() {
        return new TopicExchange("academico.eventos");
    }

    @Bean
    Queue colaNotas() {
        return new Queue(COLA, true);
    }

    @Bean
    Binding enlaceNotas(Queue colaNotas, TopicExchange academicoExchange) {
        return BindingBuilder.bind(colaNotas).to(academicoExchange).with("nota.publicada");
    }
}
