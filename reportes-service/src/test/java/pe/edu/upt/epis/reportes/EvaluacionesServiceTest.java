package pe.edu.upt.epis.reportes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.reportes.application.port.in.GestionarEvaluacionesUseCase.DatosEvaluacion;
import pe.edu.upt.epis.reportes.application.service.AutorizacionSeccion;
import pe.edu.upt.epis.reportes.application.service.EvaluacionesService;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluacionesServiceTest {

    private final EnMemoria memoria = new EnMemoria();
    private final List<String> auditoria = new ArrayList<>();
    private EvaluacionesService servicio;

    @BeforeEach
    void preparar() {
        servicio = new EvaluacionesService(memoria.evaluacionRepo, memoria.notaRepo,
                new AutorizacionSeccion(memoria.estudiantes), (accion, usuario, detalle) -> auditoria.add(accion));
    }

    private Evaluacion crear(String nombre, double peso) {
        return servicio.crear(10L, new DatosEvaluacion(nombre, peso, LocalDate.of(2026, 10, 15)), "docente", false);
    }

    @Test
    void creaEvaluacionesHastaCompletarElCienPorCiento() {
        Evaluacion parcial = crear("  Examen parcial ", 40);
        crear("Examen final", 60);

        assertEquals("Examen parcial", parcial.nombre());
        assertEquals("docente", parcial.creadaPor());
        assertEquals(LocalDate.of(2026, 10, 15), parcial.fecha());
        assertEquals(2, servicio.listar(10L).size());
        var e = assertThrows(ReglaNegocioException.class, () -> crear("Proyecto", 1));
        assertTrue(e.getMessage().contains("disponible: 0.00"));
        assertTrue(auditoria.contains("EVALUACION_CREADA"));
    }

    @Test
    void validaPesoYNombre() {
        assertThrows(ReglaNegocioException.class, () -> crear("Práctica", 0));
        assertThrows(ReglaNegocioException.class, () -> crear("Práctica", -5));
        assertThrows(ReglaNegocioException.class, () -> crear("Práctica", 100.5));
        assertThrows(ReglaNegocioException.class, () -> crear(" ", 10));
        crear("Práctica 1", 20);
        assertThrows(ReglaNegocioException.class, () -> crear("práctica 1", 10));
    }

    @Test
    void soloElDocenteDeLaSeccionOElAdministrador() {
        var datos = new DatosEvaluacion("Práctica", 20, null);
        assertThrows(AccesoDenegadoException.class, () -> servicio.crear(10L, datos, "otro", false));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.crear(99L, datos, "admin", true));
        servicio.crear(20L, datos, "admin", true);
        assertEquals(1, servicio.listar(20L).size());
    }

    @Test
    void actualizarNoSeCuentaASiMismaAlSumarPesos() {
        Evaluacion parcial = crear("Parcial", 60);
        crear("Final", 40);

        Evaluacion editada = servicio.actualizar(parcial.id(), new DatosEvaluacion("Examen parcial", 60, null),
                "docente", false);
        assertEquals("Examen parcial", editada.nombre());
        assertEquals("docente", editada.creadaPor());
        assertThrows(ReglaNegocioException.class, () -> servicio.actualizar(parcial.id(),
                new DatosEvaluacion("Examen parcial", 61, null), "docente", false));
        assertThrows(ReglaNegocioException.class, () -> servicio.actualizar(parcial.id(),
                new DatosEvaluacion("final", 60, null), "docente", false));
        assertThrows(AccesoDenegadoException.class, () -> servicio.actualizar(parcial.id(),
                new DatosEvaluacion("X", 10, null), "otro", false));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.actualizar(999L,
                new DatosEvaluacion("X", 10, null), "docente", false));
        assertTrue(auditoria.contains("EVALUACION_ACTUALIZADA"));
    }

    @Test
    void soloSeEliminaSiNoTieneNotas() {
        Evaluacion conNotas = crear("Parcial", 50);
        Evaluacion vacia = crear("Final", 50);
        memoria.notaRepo.guardar(new pe.edu.upt.epis.reportes.domain.model.Nota(null, "2021000001", "Ana", 1L, 10L,
                "INF-101", "Ingeniería de Software", "A", "2026-II", conNotas.id(), "Parcial", 15,
                LocalDateTime.now(), "docente", null, null));

        var e = assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(conNotas.id(), "docente", false));
        assertTrue(e.getMessage().contains("1 nota(s)"));
        assertThrows(AccesoDenegadoException.class, () -> servicio.eliminar(vacia.id(), "otro", false));
        servicio.eliminar(vacia.id(), "docente", false);
        assertEquals(1, servicio.listar(10L).size());
        assertTrue(auditoria.contains("EVALUACION_ELIMINADA"));
    }
}
