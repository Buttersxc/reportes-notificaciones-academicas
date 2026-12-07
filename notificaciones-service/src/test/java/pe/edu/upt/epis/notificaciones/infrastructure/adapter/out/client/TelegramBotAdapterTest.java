package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class TelegramBotAdapterTest {

    @Test
    void pideElNombreDelBotUnaSolaVez() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://telegram.test");
        MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
        servidor.expect(once(), requestTo("https://telegram.test/botTOKEN/getMe"))
                .andRespond(withSuccess("{\"ok\":true,\"result\":{\"id\":1,\"is_bot\":true,\"username\":\"BotEpis\"}}",
                        MediaType.APPLICATION_JSON));
        TelegramBotAdapter adapter = new TelegramBotAdapter(builder.build(), "TOKEN");

        assertEquals(Optional.of("BotEpis"), adapter.nombreBot());
        assertEquals(Optional.of("BotEpis"), adapter.nombreBot());
        assertFalse(adapter.simulado());
        servidor.verify();
    }
}
