package pe.edu.upt.epis.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import pe.edu.upt.epis.common.security.JwtService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * El gateway como OAuth2 Resource Server. Un microservicio falso responde 200 a todo y guarda el Authorization que
 * le llega: así se ve qué peticiones pasan la seguridad y que el token se reenvía intacto.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.jwt.secret=" + SeguridadGatewayTest.CLAVE)
@AutoConfigureWebTestClient
class SeguridadGatewayTest {

    static final String CLAVE = "clave-de-pruebas-del-gateway-de-32-bytes!";
    private static final AtomicReference<String> RECIBIDO = new AtomicReference<>();
    private static final HttpServer MICROSERVICIO = iniciarMicroservicioFalso();

    @Autowired
    WebTestClient web;
    /** El JwtService del gateway solo valida; los tokens de prueba se emiten con la misma clave. */
    private final JwtService jwt = new JwtService(CLAVE, 5);

    private static HttpServer iniciarMicroservicioFalso() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/", intercambio -> {
                RECIBIDO.set(intercambio.getRequestHeaders().getFirst("Authorization"));
                byte[] cuerpo = "{}".getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().add("Content-Type", "application/json");
                intercambio.sendResponseHeaders(200, cuerpo.length);
                intercambio.getResponseBody().write(cuerpo);
                intercambio.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void rutas(DynamicPropertyRegistry registro) {
        String url = "http://127.0.0.1:" + MICROSERVICIO.getAddress().getPort();
        registro.add("USUARIOS_URL", () -> url);
        registro.add("REPORTES_URL", () -> url);
    }

    @AfterAll
    static void detener() {
        MICROSERVICIO.stop(0);
    }

    @Test
    void apiSinTokenDevuelve401ConCabeceraBearer() {
        web.get().uri("/api/reportes/mis-notas").exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("WWW-Authenticate", "Bearer")
                .expectBody().jsonPath("$.error").isEqualTo("No autenticado");
    }

    @Test
    void tokenInvalidoVencidoOAjenoDevuelve401() {
        web.get().uri("/api/reportes/mis-notas").header("Authorization", "Bearer basura").exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("WWW-Authenticate", "Bearer error=\"invalid_token\"")
                .expectBody().jsonPath("$.error").isEqualTo("Token inválido o vencido");
        // emitido hace 10 minutos con 5 de vigencia
        String vencido = new JwtService(CLAVE, 5, Clock.offset(Clock.systemUTC(), Duration.ofMinutes(-10)))
                .generar("ana", "ESTUDIANTE", "2021000001");
        String ajeno = new JwtService("otra-clave-cualquiera-de-32-bytes-o-mas!", 5).generar("ana", "ADMINISTRADOR", null);
        for (String token : new String[]{vencido, ajeno}) {
            web.get().uri("/api/reportes/mis-notas").header("Authorization", "Bearer " + token).exchange()
                    .expectStatus().isUnauthorized();
        }
    }

    @Test
    void tokenInternoDeServicioNoSeAceptaDesdeFuera() {
        web.get().uri("/api/reportes/mis-notas").header("Authorization", "Bearer " + jwt.tokenServicio("reportes-service"))
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void tokenDeUsuarioPasaAlMicroservicioSinCambios() {
        String token = jwt.generar("ana", "ESTUDIANTE", "2021000001");
        web.get().uri("/api/reportes/mis-notas").header("Authorization", "Bearer " + token).exchange()
                .expectStatus().isOk();
        assertEquals("Bearer " + token, RECIBIDO.get());
    }

    @Test
    void loginClienteWebYSaludNoPidenToken() {
        web.post().uri("/api/auth/login").header("Content-Type", "application/json").bodyValue("{}").exchange()
                .expectStatus().isOk();
        web.get().uri("/").exchange().expectStatus().isOk();
        web.get().uri("/actuator/health").exchange().expectStatus().isOk();
    }
}
