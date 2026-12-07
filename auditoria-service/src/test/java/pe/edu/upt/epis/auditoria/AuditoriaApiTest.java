package pe.edu.upt.epis.auditoria;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upt.epis.common.security.JwtService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditoriaApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    @org.springframework.beans.factory.annotation.Value("${app.jwt.secret}")
    String secreto;

    private String registro(String accion) {
        return "{\"servicio\":\"reportes-service\",\"accion\":\"" + accion + "\",\"usuario\":\"docente\",\"detalle\":\"x\"}";
    }

    @Test
    void servicioRegistraYAdministradorConsultaConFiltros() throws Exception {
        String servicio = "Bearer " + jwt.tokenServicio("reportes-service");
        String admin = "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null);

        mvc.perform(post("/api/auditoria").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("NOTA_PUBLICADA")).header("Authorization", servicio))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auditoria").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("LOGIN")).header("Authorization", servicio))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/auditoria").param("accion", "NOTA_PUBLICADA").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].usuario").value("docente"));
        mvc.perform(get("/api/auditoria").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accion").value("LOGIN"));
    }

    @Test
    void docenteNoPuedeConsultarNiRegistrar() throws Exception {
        String docente = "Bearer " + jwt.generar("docente", "DOCENTE", null);
        mvc.perform(get("/api/auditoria").header("Authorization", docente)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auditoria").contentType(MediaType.APPLICATION_JSON)
                        .content(registro("X")).header("Authorization", docente))
                .andExpect(status().isForbidden());
    }

    @Test
    void validaCamposObligatorios() throws Exception {
        mvc.perform(post("/api/auditoria").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"servicio\":\"\"}")
                        .header("Authorization", "Bearer " + jwt.tokenServicio("x")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void soloElAdministradorVeElResumen() throws Exception {
        mvc.perform(post("/api/auditoria").contentType(MediaType.APPLICATION_JSON).content(registro("RESUMEN"))
                        .header("Authorization", "Bearer " + jwt.tokenServicio("reportes-service")))
                .andExpect(status().isCreated());
        String admin = "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null);
        mvc.perform(get("/api/auditoria/resumen").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.ultimas24h").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$['porServicio']['reportes-service']").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/auditoria/resumen").header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void elResourceServerRechazaTokensVencidosAjenosOSinToken() throws Exception {
        String vencido = "Bearer " + new JwtService(secreto, 5, java.time.Clock.offset(java.time.Clock.systemUTC(), java.time.Duration.ofMinutes(-10))).generar("admin", "ADMINISTRADOR", null);
        String ajeno = "Bearer " + new JwtService("otra-clave-cualquiera-de-32-bytes-o-mas!", 5)
                .generar("admin", "ADMINISTRADOR", null);
        for (String token : new String[]{vencido, ajeno, "Bearer basura"}) {
            mvc.perform(get("/api/auditoria").header("Authorization", token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Bearer error=\"invalid_token\"")))
                    .andExpect(jsonPath("$.error").value("Token inválido o vencido"));
        }
        mvc.perform(get("/api/auditoria"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.error").value("No autenticado"));
    }
}
