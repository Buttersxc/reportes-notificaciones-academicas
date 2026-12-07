package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;
import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;

import java.util.Map;
import java.util.Optional;

/** Envío real con la Bot API de Telegram. Nunca incluye el token en mensajes de error. */
class TelegramBotAdapter implements TelegramPort {

    private final RestClient cliente;
    private final String token;
    /** Se pide a Telegram (getMe) la primera vez que hace falta y se recuerda. */
    private volatile String nombreBot;

    TelegramBotAdapter(RestClient cliente, String token) {
        this.cliente = cliente;
        this.token = token;
    }

    @Override
    public EstadoEnvio enviar(String chatId, String texto) {
        try {
            cliente.post().uri("/bot{token}/sendMessage", token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", texto))
                    .retrieve().toBodilessEntity();
            return EstadoEnvio.ENVIADO;
        } catch (RestClientResponseException e) {
            throw new ServicioNoDisponibleException("Telegram rechazó el mensaje (HTTP " + e.getStatusCode().value() + ")");
        } catch (RestClientException e) {
            throw new ServicioNoDisponibleException("Sin conexión con Telegram");
        }
    }

    @Override
    public boolean simulado() {
        return false;
    }

    @Override
    public Optional<String> nombreBot() {
        if (nombreBot == null) {
            try {
                RespuestaGetMe r = cliente.get().uri("/bot{token}/getMe", token).retrieve().body(RespuestaGetMe.class);
                if (r != null && r.result() != null) {
                    nombreBot = r.result().username();
                }
            } catch (RestClientException e) {
                // sin el nombre solo falta el enlace directo: el estudiante puede escribir /start CODIGO al bot
            }
        }
        return Optional.ofNullable(nombreBot);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespuestaGetMe(boolean ok, Bot result) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Bot(String username) {
    }
}
