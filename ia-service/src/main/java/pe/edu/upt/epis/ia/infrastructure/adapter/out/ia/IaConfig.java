package pe.edu.upt.epis.ia.infrastructure.adapter.out.ia;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import pe.edu.upt.epis.ia.application.port.out.GeneradorIAPort;

import java.time.Duration;
import java.util.Optional;

/** Selecciona el proveedor de IA: reglas (sin IA externa), openai o local. */
@Configuration
public class IaConfig {

    @Bean
    GeneradorIAPort generadorIA(@Value("${app.ia.proveedor}") String proveedor,
                                @Value("${app.ia.base-url}") String baseUrl,
                                @Value("${app.ia.api-key:}") String apiKey,
                                @Value("${app.ia.modelo}") String modelo, ObjectMapper mapper) {
        if ("reglas".equalsIgnoreCase(proveedor)) {
            return solicitud -> Optional.empty();
        }
        if ("openai".equalsIgnoreCase(proveedor) && apiKey.isBlank()) {
            throw new IllegalStateException("IA_PROVEEDOR=openai requiere la variable OPENAI_API_KEY");
        }
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(30));
        RestClient.Builder cliente = RestClient.builder().baseUrl(baseUrl).requestFactory(factory);
        if (!apiKey.isBlank()) {
            cliente.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        return new OpenAiCompatibleAdapter(cliente.build(), mapper, modelo);
    }
}
