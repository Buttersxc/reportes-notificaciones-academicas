package pe.edu.upt.epis.usuarios;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upt.epis.usuarios.application.port.out.EstudiantesPort;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Arranque como en producción: sin usuarios de demostración, solo el administrador de ADMIN_USERNAME/ADMIN_PASSWORD. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:usuarios-produccion;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "app.seed.enabled=false",
        "app.admin-inicial.usuario=director",
        "app.admin-inicial.password=ClaveInicial2026"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdministradorInicialTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @MockitoBean
    EstudiantesPort estudiantes;

    private String login(String usuario, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", usuario, "password", password))))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void sinSemillaSoloExisteElAdministradorInicial() throws Exception {
        String token = json.readTree(login("director", "ClaveInicial2026")).get("token").asText();
        mvc.perform(get("/api/usuarios").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("director"))
                .andExpect(jsonPath("$[0].rol").value("ADMINISTRADOR"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("username", "admin", "password", "Cambiar123*"))))
                .andExpect(status().isUnauthorized());
    }
}
