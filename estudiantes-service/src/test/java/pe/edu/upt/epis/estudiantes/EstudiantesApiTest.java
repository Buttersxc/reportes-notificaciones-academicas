package pe.edu.upt.epis.estudiantes;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.common.security.JwtService;
import pe.edu.upt.epis.estudiantes.application.port.out.UsuariosPort;
import pe.edu.upt.epis.estudiantes.domain.model.CuentaUsuario;

import java.util.Optional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EstudiantesApiTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    /** El MS Usuarios no corre en las pruebas: se simulan sus cuentas. */
    @MockitoBean
    UsuariosPort usuarios;

    private String bearer(String usuario, String rol, String codigo) {
        return "Bearer " + jwt.generar(usuario, rol, codigo);
    }

    @Test
    void sinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/cursos")).andExpect(status().isUnauthorized());
    }

    @Test
    void estudianteVeSoloSusMatriculas() throws Exception {
        String propio = bearer("estudiante", "ESTUDIANTE", "2021000001");
        mvc.perform(get("/api/estudiantes/2021000001/matriculas").header("Authorization", propio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreCurso").value("Ingeniería de Software"))
                .andExpect(jsonPath("$[0].codigoSeccion").value("A"));
        mvc.perform(get("/api/estudiantes/2020999999/matriculas").header("Authorization", propio))
                .andExpect(status().isForbidden());
    }

    @Test
    void servicioInternoPuedeConsultarCualquierEstudiante() throws Exception {
        mvc.perform(get("/api/estudiantes/2021000001").header("Authorization",
                        "Bearer " + jwt.tokenServicio("reportes-service")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombres").value("Ana"));
    }

    @Test
    void soloAdministradorMatricula() throws Exception {
        String cuerpo = "{\"codigoEstudiante\":\"2021000001\",\"seccionId\":1}";
        mvc.perform(post("/api/matriculas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("Authorization", bearer("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        // ya está matriculado (semilla): regla de negocio -> 422
        mvc.perform(post("/api/matriculas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void seccionPorIdIncluyeAlDocente() throws Exception {
        String servicio = "Bearer " + jwt.tokenServicio("reportes-service");
        mvc.perform(get("/api/secciones/1").header("Authorization", servicio))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.docente").value("docente"))
                .andExpect(jsonPath("$.periodo").value("2026-II"));
        mvc.perform(get("/api/secciones/999").header("Authorization", servicio))
                .andExpect(status().isNotFound());
    }

    private org.springframework.test.web.servlet.ResultActions crearSeccion(String docente) throws Exception {
        return mvc.perform(post("/api/secciones").contentType(MediaType.APPLICATION_JSON)
                .content("{\"cursoId\":1,\"codigo\":\"B\",\"periodo\":\"2026-II\",\"docente\":\"" + docente + "\"}")
                .header("Authorization", bearer("admin", "ADMINISTRADOR", null)));
    }

    @Test
    void laSeccionSoloSeAsignaAUnDocenteActivoQueExiste() throws Exception {
        when(usuarios.buscar(anyString())).thenReturn(Optional.empty());
        when(usuarios.buscar("admin")).thenReturn(Optional.of(new CuentaUsuario("admin", "ADMINISTRADOR", true)));
        when(usuarios.buscar("inactivo")).thenReturn(Optional.of(new CuentaUsuario("inactivo", "DOCENTE", false)));
        when(usuarios.buscar("maria")).thenReturn(Optional.of(new CuentaUsuario("maria", "DOCENTE", true)));

        crearSeccion("").andExpect(status().isBadRequest());
        crearSeccion("nadie").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("No existe el usuario 'nadie'"));
        crearSeccion("admin").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("El usuario 'admin' no es docente (rol ADMINISTRADOR)"));
        crearSeccion("inactivo").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("El docente 'inactivo' está desactivado"));
        crearSeccion("maria").andExpect(status().isCreated()).andExpect(jsonPath("$.docente").value("maria"));
    }

    @Test
    void elAdministradorReasignaElDocenteDeUnaSeccion() throws Exception {
        when(usuarios.buscar("docente")).thenReturn(Optional.of(new CuentaUsuario("docente", "DOCENTE", true)));
        when(usuarios.buscar("pedro")).thenReturn(Optional.of(new CuentaUsuario("pedro", "DOCENTE", true)));
        String admin = bearer("admin", "ADMINISTRADOR", null);
        String cuerpo = "{\"docente\":\"pedro\"}";

        mvc.perform(put("/api/secciones/1/docente").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("Authorization", bearer("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/secciones/1/docente").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.docente").value("pedro"));
        mvc.perform(put("/api/secciones/999/docente").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                        .header("Authorization", admin))
                .andExpect(status().isNotFound());

        // sin el MS Usuarios no se puede comprobar al docente: 503 y la sección no cambia
        doThrow(new ServicioNoDisponibleException("El MS Usuarios no está disponible")).when(usuarios).buscar("docente");
        mvc.perform(put("/api/secciones/1/docente").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"docente\":\"docente\"}").header("Authorization", admin))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/secciones/1").header("Authorization", admin))
                .andExpect(jsonPath("$.docente").value("pedro"));

        // se deja la semilla como estaba para las demás pruebas
        doReturn(Optional.of(new CuentaUsuario("docente", "DOCENTE", true))).when(usuarios).buscar("docente");
        mvc.perform(put("/api/secciones/1/docente").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"docente\":\"docente\"}").header("Authorization", admin))
                .andExpect(status().isOk());
    }

    @Test
    void docenteVeSoloLosAlumnosDeSusSecciones() throws Exception {
        String docente = bearer("docente", "DOCENTE", null);
        mvc.perform(get("/api/secciones/1/estudiantes").header("Authorization", docente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoEstudiante").value("2021000001"))
                .andExpect(jsonPath("$[0].nombreEstudiante").value("Ana Torres Quispe"))
                .andExpect(jsonPath("$[0].codigoSeccion").value("A"));
        // otro docente no ve la sección ajena; el administrador ve todas
        mvc.perform(get("/api/secciones/1/estudiantes").header("Authorization", bearer("pedro", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/secciones/1/estudiantes").header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoEstudiante").value("2021000001"));
        mvc.perform(get("/api/secciones/999/estudiantes").header("Authorization", docente))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/secciones/1/estudiantes").header("Authorization", bearer("estudiante", "ESTUDIANTE", "2021000001")))
                .andExpect(status().isForbidden());
        // ya no consulta el padrón completo ni estudiantes sueltos
        mvc.perform(get("/api/estudiantes").header("Authorization", docente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("No tienes permiso para esta operación"));
        mvc.perform(get("/api/estudiantes/2021000001").header("Authorization", docente)).andExpect(status().isForbidden());
        mvc.perform(get("/api/estudiantes/2021000001/matriculas").header("Authorization", docente))
                .andExpect(status().isForbidden());
    }

    @Test
    void estudianteInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/estudiantes/000").header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isNotFound());
    }

    @Test
    void soloElAdministradorVeElResumenAcademico() throws Exception {
        mvc.perform(get("/api/academico/resumen").header("Authorization", bearer("admin", "ADMINISTRADOR", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estudiantes").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.cursos").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.secciones").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.matriculas").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        mvc.perform(get("/api/academico/resumen").header("Authorization", bearer("docente", "DOCENTE", null)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/academico/resumen").header("Authorization", bearer("estudiante", "ESTUDIANTE", "2021000001")))
                .andExpect(status().isForbidden());
    }
}
