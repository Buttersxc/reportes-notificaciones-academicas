package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import pe.edu.upt.epis.common.client.AuditoriaClient;
import pe.edu.upt.epis.common.client.ClienteHttp;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.notificaciones.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.notificaciones.application.port.out.IaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;

import java.time.Duration;

/** Crea los adaptadores de salida: MS IA, MS Estudiantes, MS Auditoría y Telegram. */
@Configuration
public class ClientesConfig {

    @Bean
    IaPort iaPort(@Value("${app.clients.ia-url}") String url, JwtService jwt,
                  @Value("${spring.application.name}") String nombre) {
        return new IaRestAdapter(ClienteHttp.crear(url, jwt, nombre, 40));
    }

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

    @Bean
    TelegramPort telegramPort(@Value("${app.telegram.token:}") String token,
                              @Value("${app.telegram.api-url}") String apiUrl) {
        if (token.isBlank()) {
            return new TelegramSimuladoAdapter();
        }
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return new TelegramBotAdapter(RestClient.builder().baseUrl(apiUrl).requestFactory(factory).build(), token);
    }
}
