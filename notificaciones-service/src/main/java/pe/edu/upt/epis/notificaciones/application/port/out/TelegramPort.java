package pe.edu.upt.epis.notificaciones.application.port.out;

import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;

import java.util.Optional;

public interface TelegramPort {

    /** Devuelve ENVIADO o SIMULADO (sin token); lanza ServicioNoDisponibleException si Telegram falla. */
    EstadoEnvio enviar(String chatId, String texto);

    /** true si no hay bot real (sin token): los mensajes solo quedan en el log. */
    boolean simulado();

    /** Usuario del bot sin @ (para el enlace https://t.me/bot?start=CODIGO); vacío si no se conoce. */
    Optional<String> nombreBot();
}
