package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;

import java.time.Duration;

/** Escucha al bot solo si hay token y TELEGRAM_POLLING no está en false (sin token todo es simulado). */
@Configuration
@ConditionalOnExpression("'${app.telegram.token:}' != '' and '${app.telegram.polling:true}' == 'true'")
class TelegramBotConfig {

    @Bean
    TelegramLongPolling telegramLongPolling(@Value("${app.telegram.token}") String token,
                                            @Value("${app.telegram.api-url}") String apiUrl,
                                            AtenderBotUseCase bot) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        // la consulta queda abierta hasta ESPERA_SEG: el tiempo de lectura debe superarlo
        factory.setReadTimeout(Duration.ofSeconds(TelegramLongPolling.ESPERA_SEG + 15L));
        return new TelegramLongPolling(RestClient.builder().baseUrl(apiUrl).requestFactory(factory).build(),
                token, bot);
    }
}
