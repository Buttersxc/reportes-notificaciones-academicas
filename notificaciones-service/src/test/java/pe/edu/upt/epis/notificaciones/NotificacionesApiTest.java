package pe.edu.upt.epis.notificaciones;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.notificaciones.application.port.out.EstudiantesPort;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificacionesApiTest {

    private static final String EVENTO = "{\"codigoEstudiante\":\"2021000001\",\"nombreEstudiante\":\"Ana Torres\","
            + "\"codigoCurso\":\"INF-101\",\"nombreCurso\":\"Ingeniería de Software\",\"seccion\":\"A\","
            + "\"periodo\":\"2026-II\",\"evaluacion\":\"Examen\",\"nota\":16.5,\"promedioCurso\":15.25,"
            + "\"evaluacionesRegistradas\":2}";

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    /** El MS Estudiantes no corre en las pruebas: se simula qué códigos existen. */
    @MockitoBean
    EstudiantesPort estudiantes;

    @BeforeEach
    void estudiantesRegistrados() {
        when(estudiantes.existeEstudiante("2021000001")).thenReturn(true);
    }

    @Test
    void flujoVincularNotificarYConsultarHistorial() throws Exception {
        String estudiante = "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001");
        String servicio = "Bearer " + jwt.tokenServicio("reportes-service");

        // el estudiante pide su código y (sin bot real) simula el /start que enviaría por Telegram
        String instrucciones = mvc.perform(post("/api/notificaciones/vinculos/2021000001/codigo")
                        .header("Authorization", estudiante))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.simulado").value(true))
                .andExpect(jsonPath("$.enlace").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String codigo = instrucciones.replaceAll(".*\"codigo\":\"([A-Z0-9]+)\".*", "$1");
        mvc.perform(post("/api/notificaciones/telegram/simular").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chatId\":\"987654321\",\"texto\":\"/start " + codigo + "\"}")
                        .header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respuesta").value(org.hamcrest.Matchers.startsWith("¡Listo!")));
        mvc.perform(get("/api/notificaciones/vinculos/2021000001").header("Authorization", estudiante))
                .andExpect(jsonPath("$.chatId").value("987654321"))
                .andExpect(jsonPath("$.activo").value(true));

        // Sin token de bot el envío es SIMULADO y la IA caída no impide notificar
        mvc.perform(post("/api/notificaciones/nota").contentType(MediaType.APPLICATION_JSON).content(EVENTO)
                        .header("Authorization", servicio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("SIMULADO"));

        mvc.perform(get("/api/notificaciones/historial/2021000001").header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mensaje").value(org.hamcrest.Matchers.containsString("16.50")));
        // el docente ve las notas de sus alumnos en Reportes, no el historial de avisos
        mvc.perform(get("/api/notificaciones/historial/2021000001")
                        .header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void eventoDeCorreccionLlegaPorRest() throws Exception {
        String servicio = "Bearer " + jwt.tokenServicio("reportes-service");
        String correccion = EVENTO.replace("}", ",\"correccion\":true}");
        mvc.perform(post("/api/notificaciones/nota").contentType(MediaType.APPLICATION_JSON).content(correccion)
                        .header("Authorization", servicio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalle").value(org.hamcrest.Matchers.startsWith("Corrección de nota.")));
    }

    @Test
    void elAdministradorNoVinculaUnCodigoInexistente() throws Exception {
        mvc.perform(post("/api/notificaciones/vinculos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoEstudiante\":\"2099999999\",\"chatId\":\"987654321\"}")
                        .header("Authorization", "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void elEstudiantePausaYReanudaSusNotificaciones() throws Exception {
        String estudiante = "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001");
        mvc.perform(post("/api/notificaciones/vinculos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigoEstudiante\":\"2021000001\",\"chatId\":\"987654321\"}")
                .header("Authorization", "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isCreated());

        mvc.perform(patch("/api/notificaciones/vinculos/2021000001/estado?activo=false").header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        mvc.perform(get("/api/notificaciones/vinculos/2021000001").header("Authorization", estudiante))
                .andExpect(jsonPath("$.activo").value(false));
        // no puede tocar el vínculo de otro estudiante
        mvc.perform(patch("/api/notificaciones/vinculos/2021000002/estado?activo=false").header("Authorization", estudiante))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/notificaciones/nota").contentType(MediaType.APPLICATION_JSON).content(EVENTO)
                        .header("Authorization", "Bearer " + jwt.tokenServicio("reportes-service")))
                .andExpect(jsonPath("$.estado").value("SIN_VINCULO"));

        mvc.perform(patch("/api/notificaciones/vinculos/2021000001/estado?activo=true").header("Authorization", estudiante))
                .andExpect(jsonPath("$.activo").value(true));
    }

    @Test
    void estudianteNoVinculaChatsAMano() throws Exception {
        String estudiante = "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001");
        // el chatId a mano queda para el administrador: el estudiante demuestra que el chat es suyo con /start
        mvc.perform(post("/api/notificaciones/vinculos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigoEstudiante\":\"2021000001\",\"chatId\":\"987654321\"}")
                        .header("Authorization", estudiante))
                .andExpect(status().isForbidden());
        // ni pide códigos para otro estudiante
        mvc.perform(post("/api/notificaciones/vinculos/2021000002/codigo").header("Authorization", estudiante))
                .andExpect(status().isForbidden());
        // un código inventado no vincula nada
        mvc.perform(post("/api/notificaciones/telegram/simular").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chatId\":\"987654321\",\"texto\":\"/start ZZZZ2222\"}")
                        .header("Authorization", estudiante))
                .andExpect(jsonPath("$.respuesta").value(org.hamcrest.Matchers.startsWith("El código no es válido")));
        mvc.perform(post("/api/notificaciones/telegram/simular").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"chatId\":\"987654321\",\"texto\":\"/start ZZZZ2222\"}")
                        .header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }

    /** Con MENSAJERIA=rest RabbitMQ no se usa: su ausencia no debe marcar el servicio como caído. */
    @Test
    void saludEnModoRestNoDependeDeRabbitMQ() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void soloElServicioDisparaNotificaciones() throws Exception {
        mvc.perform(post("/api/notificaciones/nota").contentType(MediaType.APPLICATION_JSON).content(EVENTO)
                        .header("Authorization", "Bearer " + jwt.generar("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void soloElAdministradorVeElResumen() throws Exception {
        mvc.perform(get("/api/notificaciones/resumen")
                        .header("Authorization", "Bearer " + jwt.generar("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vinculos").isNumber())
                .andExpect(jsonPath("$.vinculosActivos").isNumber())
                .andExpect(jsonPath("$.envios").isNumber())
                .andExpect(jsonPath("$.enviosPorEstado.ENVIADO").isNumber())
                .andExpect(jsonPath("$.enviosPorEstado.SIMULADO").isNumber())
                .andExpect(jsonPath("$.enviosPorEstado.FALLIDO").isNumber())
                .andExpect(jsonPath("$.enviosPorEstado.SIN_VINCULO").isNumber());
        mvc.perform(get("/api/notificaciones/resumen")
                        .header("Authorization", "Bearer " + jwt.generar("estudiante", "ESTUDIANTE", "2021000001")))
                .andExpect(status().isForbidden());
    }
}
