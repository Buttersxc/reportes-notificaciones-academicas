package pe.edu.upt.epis.common.client;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import pe.edu.upt.epis.common.security.JwtService;

import java.time.Duration;

/** Fábrica de RestClient para llamadas entre microservicios, firmadas con un token de servicio. */
public final class ClienteHttp {

    private ClienteHttp() {
    }

    public static RestClient crear(String baseUrl, JwtService jwt, String nombreServicio, int timeoutSegundos) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSegundos));
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor((req, body, ejecucion) -> {
                    req.getHeaders().setBearerAuth(jwt.tokenServicio(nombreServicio));
                    return ejecucion.execute(req, body);
                })
                .build();
    }
}
