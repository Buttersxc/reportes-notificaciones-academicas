package pe.edu.upt.epis.notificaciones.infrastructure.adapter.in.telegram;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pe.edu.upt.epis.notificaciones.application.port.in.AtenderBotUseCase;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** getUpdates contra un servidor HTTP simulado: no se llama a Telegram. */
class TelegramLongPollingTest {

    private static final String UPDATES = """
            {"ok":true,"result":[
              {"update_id":10,"message":{"message_id":1,"chat":{"id":555666777,"type":"private"},"text":"/start ABCD2345"}},
              {"update_id":11,"message":{"message_id":2,"chat":{"id":-100200300,"type":"group"},"text":"/start ABCD2345"}},
              {"update_id":12,"edited_message":{"message_id":1,"chat":{"id":555666777,"type":"private"},"text":"x"}},
              {"update_id":13,"message":{"message_id":3,"chat":{"id":555666777,"type":"private"},"sticker":{}}}
            ]}""";

    @Test
    void atiendeSoloTextosDeChatsPrivadosYConfirmaLoLeido() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://telegram.test");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(requestTo("https://telegram.test/botTOKEN/getUpdates?timeout=0&offset=0"))
                .andRespond(withSuccess(UPDATES, MediaType.APPLICATION_JSON));
        servidor.expect(requestTo("https://telegram.test/botTOKEN/getUpdates?timeout=0&offset=14"))
                .andRespond(withSuccess("{\"ok\":true,\"result\":[]}", MediaType.APPLICATION_JSON));

        List<String> atendidos = new ArrayList<>();
        AtenderBotUseCase bot = new AtenderBotUseCase() {
            public String atender(String chatId, String texto) {
                atendidos.add(chatId + "|" + texto);
                return "ok";
            }

            public String simular(String chatId, String texto) {
                throw new UnsupportedOperationException();
            }
        };
        TelegramLongPolling polling = new TelegramLongPolling(builder.build(), "TOKEN", bot);

        assertEquals(1, polling.consultar(0));
        assertEquals(List.of("555666777|/start ABCD2345"), atendidos);
        assertEquals(14, polling.offset());
        assertEquals(0, polling.consultar(0));
        servidor.verify();
    }
}
