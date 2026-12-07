package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.telegram;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;

import java.util.List;

/**
 * Recibe los mensajes que los estudiantes escriben al bot con long polling (getUpdates): no necesita webhook,
 * dominio ni IP pública. Solo se activa con TELEGRAM_BOT_TOKEN. Atiende únicamente chats privados.
 * Nunca escribe el token en el log (las excepciones de RestClient incluyen la URL, que lo contiene).
 */
class TelegramLongPolling implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(TelegramLongPolling.class);
    /** Segundos que Telegram mantiene abierta cada consulta si no hay mensajes. */
    static final int ESPERA_SEG = 25;

    private final RestClient cliente;
    private final String token;
    private final AtenderBotUseCase bot;
    private volatile boolean activo;
    private Thread hilo;
    /** Siguiente update_id a pedir: Telegram descarta los anteriores al confirmar con offset. */
    private long offset;

    TelegramLongPolling(RestClient cliente, String token, AtenderBotUseCase bot) {
        this.cliente = cliente;
        this.token = token;
        this.bot = bot;
    }

    @Override
    public void start() {
        activo = true;
        hilo = new Thread(this::escuchar, "telegram-long-polling");
        hilo.setDaemon(true);
        hilo.start();
        LOG.info("Bot de Telegram escuchando mensajes (long polling)");
    }

    @Override
    public void stop() {
        activo = false;
        if (hilo != null) {
            hilo.interrupt();
        }
    }

    @Override
    public boolean isRunning() {
        return activo;
    }

    private void escuchar() {
        while (activo) {
            try {
                consultar(ESPERA_SEG);
            } catch (RestClientResponseException e) {
                int codigo = e.getStatusCode().value();
                LOG.warn("Telegram respondió HTTP {} a getUpdates{}", codigo,
                        codigo == 401 ? ": revisa TELEGRAM_BOT_TOKEN"
                                : codigo == 409 ? ": el bot tiene un webhook u otra instancia lo está leyendo" : "");
                pausar(codigo == 401 ? 60 : 10);
            } catch (RestClientException e) {
                if (activo) {
                    LOG.warn("Sin conexión con Telegram; se reintenta en 10 s");
                    pausar(10);
                }
            }
        }
    }

    /** Una consulta getUpdates: atiende los mensajes de texto de chats privados y avanza el offset. */
    int consultar(int esperaSeg) {
        Respuesta r = cliente.get().uri("/bot{token}/getUpdates?timeout={t}&offset={o}", token, esperaSeg, offset)
                .retrieve().body(Respuesta.class);
        if (r == null || r.result() == null) {
            return 0;
        }
        int atendidos = 0;
        for (Update u : r.result()) {
            offset = Math.max(offset, u.updateId() + 1);
            Mensaje m = u.message();
            if (m == null || m.text() == null || m.chat() == null || !"private".equals(m.chat().type())) {
                continue;
            }
            try {
                bot.atender(String.valueOf(m.chat().id()), m.text());
                atendidos++;
            } catch (RuntimeException e) {
                LOG.warn("No se pudo atender un mensaje del bot: {}", e.getMessage());
            }
        }
        return atendidos;
    }

    long offset() {
        return offset;
    }

    private void pausar(int segundos) {
        try {
            Thread.sleep(segundos * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            activo = false;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(boolean ok, List<Update> result) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Update(@JsonProperty("update_id") long updateId, Mensaje message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Mensaje(Chat chat, String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Chat(long id, String type) {
    }
}
