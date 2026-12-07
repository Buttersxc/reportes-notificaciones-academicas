package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.telegram;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;

import static org.assertj.core.api.Assertions.assertThat;

/** El bot solo se escucha con TELEGRAM_BOT_TOKEN y si TELEGRAM_POLLING no lo apaga. */
class TelegramBotConfigTest {

    private final ApplicationContextRunner contexto = new ApplicationContextRunner()
            .withUserConfiguration(TelegramBotConfig.class)
            .withBean(AtenderBotUseCase.class, () -> new AtenderBotUseCase() {
                public String atender(String chatId, String texto) {
                    return "";
                }

                public String simular(String chatId, String texto) {
                    return "";
                }
            })
            // puerto cerrado: si llegara a consultar, falla al instante sin salir a Internet
            .withPropertyValues("app.telegram.api-url=http://localhost:1");

    @Test
    void sinTokenNoSeEscuchaAlBot() {
        contexto.withPropertyValues("app.telegram.token=")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(TelegramLongPolling.class));
    }

    @Test
    void conTokenSeEscuchaAlBot() {
        contexto.withPropertyValues("app.telegram.token=123456:ABC-def_GHI")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(TelegramLongPolling.class);
                    assertThat(ctx.getBean(TelegramLongPolling.class).isRunning()).isTrue();
                });
    }

    @Test
    void conTokenPeroPollingApagadoNoSeEscucha() {
        contexto.withPropertyValues("app.telegram.token=123456:ABC-def_GHI", "app.telegram.polling=false")
                .run(ctx -> assertThat(ctx).doesNotHaveBean(TelegramLongPolling.class));
    }
}
