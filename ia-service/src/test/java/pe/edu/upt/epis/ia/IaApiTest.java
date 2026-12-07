package pe.edu.upt.epis.ia;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IaApiTest {

    private static final String CUERPO = "{\"codigoEstudiante\":\"2021000001\",\"curso\":\"Ingeniería de Software\","
            + "\"evaluacion\":\"Examen\",\"nota\":9,\"promedioCurso\":9.5,\"evaluacionesRegistradas\":2}";

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;

    @Test
    void servicioGeneraRecomendacionYEstudianteLaConsulta() throws Exception {
        mvc.perform(post("/api/ia/recomendacion").contentType(MediaType.APPLICATION_JSON).content(CUERPO)
                        .header("Authorization", "Bearer " + jwt.tokenServicio("notificaciones-service")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.generadaPor").value("REGLAS"))
                .andExpect(jsonPath("$.sugerenciaRefuerzo").isNotEmpty());

        String estudiante = "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001");
        mvc.perform(get("/api/ia/recomendaciones/2021000001").header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/ia/recomendaciones/otro").header("Authorization", estudiante))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ia/recomendaciones/2021000001")
                        .header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/ia/recomendaciones/2021000001")
                        .header("Authorization", "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk());
    }

    @Test
    void estudianteNoPuedeGenerarRecomendaciones() throws Exception {
        mvc.perform(post("/api/ia/recomendacion").contentType(MediaType.APPLICATION_JSON).content(CUERPO)
                        .header("Authorization", "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001")))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdministradorVeElResumenDeRecomendaciones() throws Exception {
        mvc.perform(post("/api/ia/recomendacion").contentType(MediaType.APPLICATION_JSON).content(CUERPO)
                        .header("Authorization", "Bearer " + jwt.tokenServicio("notificaciones-service")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/ia/resumen").header("Authorization", "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.porOrigen.REGLAS").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/ia/resumen").header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }
}
