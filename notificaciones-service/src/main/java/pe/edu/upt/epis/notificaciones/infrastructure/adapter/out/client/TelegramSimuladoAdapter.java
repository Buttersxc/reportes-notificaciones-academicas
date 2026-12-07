package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;
import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;

import java.util.Optional;

/** Se usa cuando no hay TELEGRAM_BOT_TOKEN: deja el mensaje en el log y lo marca como SIMULADO. */
class TelegramSimuladoAdapter implements TelegramPort {

    private static final Logger LOG = LoggerFactory.getLogger(TelegramSimuladoAdapter.class);

    @Override
    public EstadoEnvio enviar(String chatId, String texto) {
        LOG.info("[Telegram SIMULADO] chat {}:\n{}", chatId, texto);
        return EstadoEnvio.SIMULADO;
    }

    @Override
    public boolean simulado() {
        return true;
    }

    @Override
    public Optional<String> nombreBot() {
        return Optional.empty();
    }
}
