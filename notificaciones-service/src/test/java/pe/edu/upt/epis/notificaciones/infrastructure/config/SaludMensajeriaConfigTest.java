package pe.edu.upt.epis.notificaciones.infrastructure.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class SaludMensajeriaConfigTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(SaludMensajeriaConfig.class);

    @Test
    void enModoRestReemplazaElChequeoDeRabbitMQ() {
        contexto.withPropertyValues("app.mensajeria=rest")
                .run(c -> assertThat(c).hasBean("rabbitHealthContributor"));
    }

    @Test
    void sinPropiedadSeAsumeModoRest() {
        contexto.run(c -> assertThat(c).hasBean("rabbitHealthContributor"));
    }

    @Test
    void enModoRabbitmqSeConservaElChequeoReal() {
        contexto.withPropertyValues("app.mensajeria=rabbitmq")
                .run(c -> assertThat(c).doesNotHaveBean("rabbitHealthContributor"));
    }
}
