package pe.edu.upt.epis.reportes;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;
import pe.edu.upt.epis.reportes.application.service.MigracionNotasHistoricas;
import pe.edu.upt.epis.reportes.domain.model.MatriculaInfo;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.reportes.domain.model.SeccionInfo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API completa sobre H2 (tablas, restricciones únicas y JSON reales); el MS Estudiantes y la notificación se simulan. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ReportesApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    @Autowired
    ObjectMapper json;
    @Autowired
    NotaRepositoryPort notaRepo;
    @Autowired
    MigracionNotasHistoricas migracion;
    @MockitoBean
    EstudiantesPort estudiantes;
    @MockitoBean
    NotificacionPort notificaciones;

    private String docente;
    private String estudiante;

    @BeforeEach
    void preparar() {
        docente = bearer("docente", "DOCENTE", null);
        estudiante = bearer("estudiante", "ESTUDIANTE", "2021000001");
        when(estudiantes.buscarSeccion(10L)).thenReturn(Optional.of(new SeccionInfo(10L, 1L, "A", "2026-II", "docente")));
        when(estudiantes.buscarMatricula("2021000001", 10L)).thenReturn(Optional.of(new MatriculaInfo(1L,
                "2021000001", "Ana Torres", 10L, "INF-101", "Ingeniería de Software", "A", "2026-II", "docente")));
    }

    private String bearer(String usuario, String rol, String codigo) {
        return "Bearer " + jwt.generar(usuario, rol, codigo);
    }

    private long crearEvaluacion(String nombre, double peso) throws Exception {
        String cuerpo = "{\"seccionId\":10,\"nombre\":\"" + nombre + "\",\"peso\":" + peso + ",\"fecha\":\"2026-10-15\"}";
        String respuesta = mvc.perform(post("/api/evaluaciones").contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo).header("Authorization", docente))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(respuesta).get("id").asLong();
    }

    private String nota(long evaluacionId, double valor) {
        return "{\"codigoEstudiante\":\"2021000001\",\"evaluacionId\":" + evaluacionId + ",\"valor\":" + valor + "}";
    }

    @Test
    void flujoEvaluacionesPublicarCorregirYReportePonderado() throws Exception {
        long practica = crearEvaluacion("Práctica 1", 30);
        long examen = crearEvaluacion("Examen final", 70);
        mvc.perform(get("/api/evaluaciones").param("seccionId", "10").header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].fecha").value("2026-10-15"));

        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(practica, 14))
                        .header("Authorization", estudiante))
                .andExpect(status().isForbidden());
        String publicada = mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON)
                        .content(nota(practica, 14)).header("Authorization", docente))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.evaluacion").value("Práctica 1"))
                .andExpect(jsonPath("$.evaluacionId").value(practica))
                .andReturn().getResponse().getContentAsString();
        long notaId = json.readTree(publicada).get("id").asLong();

        // Una sola nota por estudiante y evaluación
        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(practica, 11))
                        .header("Authorization", docente))
                .andExpect(status().isUnprocessableEntity());

        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(examen, 6))
                        .header("Authorization", docente))
                .andExpect(status().isCreated());

        mvc.perform(put("/api/notas/" + notaId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":16,\"motivo\":\"Error de digitación\"}").header("Authorization", docente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valor").value(16.0))
                .andExpect(jsonPath("$.corregidoPor").value("docente"));
        verify(notificaciones).notificarNota(argThat(NotaPublicadaEvento::correccion));

        // 16 x 0.30 + 6 x 0.70 = 9.0
        mvc.perform(get("/api/reportes/mis-notas").header("Authorization", estudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos[0].promedio").value(9.0))
                .andExpect(jsonPath("$.cursos[0].pesoEvaluado").value(100.0))
                .andExpect(jsonPath("$.cursos[0].condicion").value("DESAPROBADO"))
                .andExpect(jsonPath("$.cursos[0].notas[0].peso").value(30.0))
                .andExpect(jsonPath("$.cursos[0].notas[0].corregida").value(true));

        mvc.perform(get("/api/notas/seccion/10").header("Authorization", docente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/notas/seccion/10").header("Authorization", bearer("otro", "DOCENTE", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void reglasDeEvaluaciones() throws Exception {
        long parcial = crearEvaluacion("Parcial", 60);
        crearEvaluacion("Final", 40);

        // supera el 100 % / nombre repetido
        mvc.perform(post("/api/evaluaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seccionId\":10,\"nombre\":\"Proyecto\",\"peso\":5}").header("Authorization", docente))
                .andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/evaluaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seccionId\":10,\"nombre\":\"final\",\"peso\":1}").header("Authorization", docente))
                .andExpect(status().isUnprocessableEntity());
        // peso fuera de rango: validación del request
        mvc.perform(post("/api/evaluaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seccionId\":10,\"nombre\":\"X\",\"peso\":0}").header("Authorization", docente))
                .andExpect(status().isBadRequest());
        // otro docente / estudiante
        mvc.perform(post("/api/evaluaciones").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"seccionId\":10,\"nombre\":\"X\",\"peso\":1}")
                        .header("Authorization", bearer("otro", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/evaluaciones/" + parcial).header("Authorization", estudiante))
                .andExpect(status().isForbidden());

        mvc.perform(put("/api/evaluaciones/" + parcial).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Examen parcial\",\"peso\":55}").header("Authorization", docente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Examen parcial"));

        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(parcial, 12))
                        .header("Authorization", docente))
                .andExpect(status().isCreated());
        mvc.perform(delete("/api/evaluaciones/" + parcial).header("Authorization", docente))
                .andExpect(status().isUnprocessableEntity());

        long sinNotas = crearEvaluacion("Exposición", 5);
        mvc.perform(delete("/api/evaluaciones/" + sinNotas).header("Authorization", docente))
                .andExpect(status().isNoContent());
    }

    @Test
    void validaRangoDeLaNotaYEvaluacionInexistente() throws Exception {
        long practica = crearEvaluacion("Práctica 1", 30);
        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(practica, 25))
                        .header("Authorization", docente))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(999, 15))
                        .header("Authorization", docente))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/notas/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"valor\":15}").header("Authorization", docente))
                .andExpect(status().isBadRequest());
        verify(notificaciones, never()).notificarNota(any());
    }

    /** La migración contra la base real (H2): consultas de notas sin evaluación, conteos y restricción única. */
    @Test
    void migracionEnlazaNotasAntiguasEnLaBaseDeDatos() throws Exception {
        LocalDateTime ayer = LocalDateTime.now().minusDays(1);
        for (String[] n : new String[][]{{"2021000001", "PC1", "12"}, {"2021000002", "PC1", "15"},
                {"2021000001", "PC1", "9"}, {"2021000001", "Examen", "17"}}) {
            notaRepo.guardar(new Nota(null, n[0], "Estudiante", 1L, 10L,
                    "INF-101", "Ingeniería de Software", "A", "2026-II", null, n[1], Double.parseDouble(n[2]),
                    ayer, "docente", null, null));
        }
        var r = migracion.ejecutar();

        assertEquals(2, r.evaluacionesCreadas());
        assertEquals(3, r.notasEnlazadas());
        assertEquals(1, r.notasSinEnlazar());
        assertEquals(1, notaRepo.sinEvaluacion().size());
        mvc.perform(get("/api/evaluaciones").param("seccionId", "10").header("Authorization", docente))
                .andExpect(jsonPath("$[0].peso").value(50.0))
                .andExpect(jsonPath("$[1].peso").value(50.0))
                .andExpect(jsonPath("$[0].creadaPor").value("migracion"));
        assertEquals(0, migracion.ejecutar().notasEnlazadas());
    }

    @Test
    void docenteSoloConsultaElReporteDeSusAlumnos() throws Exception {
        when(estudiantes.matriculasDe("2021000001")).thenReturn(List.of(new MatriculaInfo(1L, "2021000001",
                "Ana Torres", 10L, "INF-101", "Ingeniería de Software", "A", "2026-II", "docente")));
        long practica = crearEvaluacion("Práctica 1", 100);
        mvc.perform(post("/api/notas").contentType(MediaType.APPLICATION_JSON).content(nota(practica, 15))
                        .header("Authorization", docente))
                .andExpect(status().isCreated());

        mvc.perform(get("/api/reportes/estudiantes/2021000001").header("Authorization", docente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreEstudiante").value("Ana Torres"))
                .andExpect(jsonPath("$.cursos[0].promedio").value(15.0));
        mvc.perform(get("/api/reportes/estudiantes/2021000001").header("Authorization", bearer("otro", "DOCENTE", null)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Solo puedes consultar el reporte de los estudiantes de tus secciones"));
        mvc.perform(get("/api/reportes/estudiantes/2021000001").header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos.length()").value(1));
        mvc.perform(get("/api/reportes/estudiantes/2021000001").header("Authorization", estudiante))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/reportes/mis-notas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/evaluaciones").param("seccionId", "10")).andExpect(status().isUnauthorized());
    }

    /** Con MENSAJERIA=rest RabbitMQ no se usa: su ausencia no debe marcar el servicio como caído. */
    @Test
    void saludEnModoRestNoDependeDeRabbitMQ() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void soloElAdministradorVeElResumenDeNotas() throws Exception {
        mvc.perform(get("/api/reportes/resumen").header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.evaluaciones").isNumber())
                .andExpect(jsonPath("$.notas").isNumber())
                .andExpect(jsonPath("$.corregidas").isNumber())
                .andExpect(jsonPath("$.aprobatorias").isNumber())
                .andExpect(jsonPath("$.desaprobatorias").isNumber())
                .andExpect(jsonPath("$.estudiantes").isNumber());
        mvc.perform(get("/api/reportes/resumen").header("Authorization", docente)).andExpect(status().isForbidden());
        mvc.perform(get("/api/reportes/resumen").header("Authorization", estudiante)).andExpect(status().isForbidden());
    }
}
