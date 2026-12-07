package pe.edu.upt.epis.usuarios;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.usuarios.application.port.out.EstudiantesPort;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Las pruebas comparten la base: no cambian las contraseñas de admin, docente ni estudiante. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsuariosApiTest {

    private static final String SEMILLA = "Cambiar123*";

    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper json;
    @Autowired
    JwtService jwt;
    /** El MS Estudiantes no corre en las pruebas: se simula qué códigos existen. */
    @MockitoBean
    EstudiantesPort estudiantes;

    private ResultActions intentarLogin(String usuario, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(java.util.Map.of("username", usuario, "password", password))));
    }

    private String login(String usuario, String password) throws Exception {
        String cuerpo = intentarLogin(usuario, password).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(cuerpo).get("token").asText();
    }

    private ResultActions enviar(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder peticion,
                                 String token, String cuerpo) throws Exception {
        return mvc.perform(peticion.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(cuerpo));
    }

    private long idDe(String token, String username) throws Exception {
        String lista = mvc.perform(get("/api/usuarios").header("Authorization", token))
                .andReturn().getResponse().getContentAsString();
        for (var u : json.readTree(lista)) {
            if (u.get("username").asText().equals(username)) {
                return u.get("id").asLong();
            }
        }
        throw new AssertionError("No existe " + username);
    }

    @Test
    void loginInvalidoDevuelve401() throws Exception {
        intentarLogin("admin", "incorrecta").andExpect(status().isUnauthorized());
    }

    @Test
    void listarUsuariosSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/usuarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void soloElAdministradorGestionaUsuarios() throws Exception {
        String docente = login("docente", SEMILLA);
        mvc.perform(get("/api/usuarios").header("Authorization", docente)).andExpect(status().isForbidden());
        enviar(put("/api/usuarios/1"), docente, "{\"rol\":\"DOCENTE\"}").andExpect(status().isForbidden());
        enviar(put("/api/usuarios/1/password"), docente, "{\"password\":\"Hackeada123\"}").andExpect(status().isForbidden());
        mvc.perform(delete("/api/usuarios/1").header("Authorization", docente)).andExpect(status().isForbidden());

        String admin = login("admin", SEMILLA);
        mvc.perform(get("/api/usuarios").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem("admin")))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void estudianteNoGestionaUsuarios() throws Exception {
        String token = login("estudiante", SEMILLA);
        mvc.perform(get("/api/usuarios").header("Authorization", token)).andExpect(status().isForbidden());
    }

    @Test
    void cicloCompletoDeUnUsuario() throws Exception {
        String admin = login("admin", SEMILLA);
        enviar(post("/api/usuarios"), admin, "{\"username\":\"maria\",\"password\":\"corta\",\"rol\":\"DOCENTE\"}")
                .andExpect(status().isUnprocessableEntity());
        enviar(post("/api/usuarios"), admin, "{\"username\":\"maria\",\"password\":\"Inicial2026\",\"rol\":\"DOCENTE\"}")
                .andExpect(status().isCreated());
        long id = idDe(admin, "maria");

        // un código que el MS Estudiantes no conoce se rechaza
        enviar(put("/api/usuarios/" + id), admin, "{\"rol\":\"ESTUDIANTE\",\"codigoEstudiante\":\"2099999999\"}")
                .andExpect(status().isUnprocessableEntity());
        when(estudiantes.existeEstudiante("2021000077")).thenReturn(true);
        // editar: pasa a estudiante con código; el username no cambia
        enviar(put("/api/usuarios/" + id), admin, "{\"rol\":\"ESTUDIANTE\",\"codigoEstudiante\":\"2021000077\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.codigoEstudiante").value("2021000077"))
                .andExpect(jsonPath("$.username").value("maria"));
        // el código de la semilla ya es de "estudiante"
        enviar(put("/api/usuarios/" + id), admin, "{\"rol\":\"ESTUDIANTE\",\"codigoEstudiante\":\"2021000001\"}")
                .andExpect(status().isUnprocessableEntity());

        // restablecer: solo entra con la nueva
        enviar(put("/api/usuarios/" + id + "/password"), admin, "{\"password\":\"Temporal2026\"}")
                .andExpect(status().isNoContent());
        intentarLogin("maria", "Inicial2026").andExpect(status().isUnauthorized());
        String maria = login("maria", "Temporal2026");

        // cambiar la propia: contraseña actual errada es 422 (no 401, que cerraría la sesión)
        enviar(put("/api/auth/password"), maria, "{\"actual\":\"Equivocada1\",\"nueva\":\"Definitiva2026\"}")
                .andExpect(status().isUnprocessableEntity());
        enviar(put("/api/auth/password"), maria, "{\"actual\":\"Temporal2026\",\"nueva\":\"Definitiva2026\"}")
                .andExpect(status().isNoContent());
        login("maria", "Definitiva2026");

        mvc.perform(delete("/api/usuarios/" + id).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/usuarios").header("Authorization", admin))
                .andExpect(jsonPath("$[*].username", not(hasItem("maria"))));
        mvc.perform(delete("/api/usuarios/" + id).header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    void elAdministradorNoPuedeDesactivarseNiEliminarse() throws Exception {
        String admin = login("admin", SEMILLA);
        long id = idDe(admin, "admin");
        mvc.perform(patch("/api/usuarios/" + id + "/estado?activo=false").header("Authorization", admin))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("No puedes desactivar tu propia cuenta"));
        mvc.perform(delete("/api/usuarios/" + id).header("Authorization", admin))
                .andExpect(status().isUnprocessableEntity());
        login("admin", SEMILLA);
    }

    @Test
    void elMsEstudiantesConsultaUnUsuarioPorSuUsername() throws Exception {
        String servicio = "Bearer " + jwt.tokenServicio("estudiantes-service");
        mvc.perform(get("/api/usuarios/username/docente").header("Authorization", servicio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("DOCENTE"))
                .andExpect(jsonPath("$.activo").value(true));
        mvc.perform(get("/api/usuarios/username/nadie").header("Authorization", servicio))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/usuarios/username/admin").header("Authorization", login("docente", SEMILLA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void cambiarPasswordExigeSesion() throws Exception {
        mvc.perform(put("/api/auth/password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actual\":\"a\",\"nueva\":\"b\"}"))
                .andExpect(status().isUnauthorized());
    }
}
