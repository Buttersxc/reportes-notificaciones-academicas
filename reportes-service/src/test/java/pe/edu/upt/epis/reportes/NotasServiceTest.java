package pe.edu.upt.epis.reportes;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase.CorregirNotaComando;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase.PublicarNotaComando;
import pe.edu.upt.epis.reportes.application.service.AutorizacionSeccion;
import pe.edu.upt.epis.reportes.application.service.NotasService;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Núcleo de aplicación probado con puertos en memoria (sin Spring ni base de datos). */
class NotasServiceTest {

    private static final String ANA = "2021000001";

    private final EnMemoria memoria = new EnMemoria();
    private final List<NotaPublicadaEvento> eventos = new ArrayList<>();
    private final List<String> auditoria = new ArrayList<>();
    private boolean notificacionCaida;
    private NotasService servicio;
    private Evaluacion practica;
    private Evaluacion examen;

    @BeforeEach
    void preparar() {
        servicio = new NotasService(memoria.notaRepo, memoria.evaluacionRepo, memoria.estudiantes,
                new AutorizacionSeccion(memoria.estudiantes),
                e -> {
                    if (notificacionCaida) {
                        throw new ServicioNoDisponibleException("caído");
                    }
                    eventos.add(e);
                },
                (accion, usuario, detalle) -> auditoria.add(accion + "|" + detalle));
        practica = memoria.evaluacion(10L, "Práctica 1", 30);
        examen = memoria.evaluacion(10L, "Examen final", 70);
    }

    private Nota publicar(String codigo, Evaluacion e, double valor, String usuario, boolean admin) {
        return servicio.publicar(new PublicarNotaComando(codigo, e.id(), valor, usuario, admin));
    }

    private boolean auditado(String accion) {
        return auditoria.stream().anyMatch(a -> a.startsWith(accion + "|"));
    }

    @Test
    void publicarGuardaNotificaConPromedioPonderadoYAudita() {
        publicar(ANA, practica, 14, "docente", false);
        assertEquals(14.0, eventos.get(0).promedioCurso());

        Nota nota = publicar(ANA, examen, 8, "docente", false);
        assertEquals(examen.id(), nota.evaluacionId());
        assertEquals("Examen final", nota.evaluacion());
        // (14 x 30 + 8 x 70) / 100 = 9.8
        assertEquals(9.8, eventos.get(1).promedioCurso());
        assertEquals(2, eventos.get(1).evaluacionesRegistradas());
        assertFalse(eventos.get(1).correccion());
        assertTrue(auditado("NOTA_PUBLICADA"));
    }

    @Test
    void elAvisoCuentaSoloLasNotasQueEntranEnElPromedio() {
        // nota antigua sin evaluación: no tiene peso y no entra en el promedio ponderado
        memoria.notaAntigua(ANA, 10L, "Trabajo antiguo", 5, LocalDateTime.now().minusDays(30));
        publicar(ANA, practica, 14, "docente", false);
        publicar(ANA, examen, 18, "docente", false);
        // (14 x 30 + 18 x 70) / 100 = 16.8, con 2 evaluaciones (la nota antigua no cuenta)
        assertEquals(16.8, eventos.get(1).promedioCurso());
        assertEquals(2, eventos.get(1).evaluacionesRegistradas());
    }

    @Test
    void rechazaNotasFueraDeEscala() {
        assertThrows(ReglaNegocioException.class, () -> publicar(ANA, practica, 21, "docente", false));
        assertThrows(ReglaNegocioException.class, () -> publicar(ANA, practica, -1, "docente", false));
    }

    @Test
    void evaluacionInexistenteOEstudianteNoMatriculadoEs404() {
        var sinEvaluacion = new PublicarNotaComando(ANA, 999L, 15, "docente", false);
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.publicar(sinEvaluacion));
        assertThrows(RecursoNoEncontradoException.class, () -> publicar("999", practica, 15, "docente", false));
    }

    @Test
    void soloElDocenteDeLaSeccionOElAdministradorPublican() {
        assertThrows(AccesoDenegadoException.class, () -> publicar(ANA, practica, 15, "otro-docente", false));
        publicar(ANA, practica, 15, "admin", true);
        assertEquals(1, memoria.notas.size());
    }

    @Test
    void unEstudianteTieneUnaSolaNotaPorEvaluacion() {
        publicar(ANA, practica, 15, "docente", false);
        var e = assertThrows(ReglaNegocioException.class, () -> publicar(ANA, practica, 12, "docente", false));
        assertTrue(e.getMessage().contains("corrígela"));
        // otro estudiante sí puede tener nota en la misma evaluación
        publicar("2021000002", practica, 12, "docente", false);
        assertEquals(2, memoria.notas.size());
    }

    @Test
    void fallaDeNotificacionNoDeshaceLaPublicacion() {
        notificacionCaida = true;
        publicar(ANA, practica, 15, "docente", false);
        assertEquals(1, memoria.notas.size());
        assertTrue(auditado("NOTIFICACION_NO_SOLICITADA"));
    }

    @Test
    void reporteCalculaPromedioPonderadoAvanceYCondicion() {
        publicar(ANA, practica, 14, "docente", false);
        var parcial = servicio.reporteDe(ANA).cursos().get(0);
        assertEquals(14.0, parcial.promedio());
        assertEquals(30.0, parcial.pesoEvaluado());
        assertEquals("APROBADO", parcial.condicion());
        assertEquals(30.0, parcial.notas().get(0).peso());

        publicar(ANA, examen, 6, "docente", false);
        var reporte = servicio.reporteDe(ANA);
        var curso = reporte.cursos().get(0);
        // 14 x 0.30 + 6 x 0.70 = 8.4
        assertEquals(8.4, curso.promedio());
        assertEquals(100.0, curso.pesoEvaluado());
        assertEquals("DESAPROBADO", curso.condicion());
        assertEquals(8.4, reporte.promedioGeneral());
        assertEquals("Ana Torres", reporte.nombreEstudiante());
    }

    @Test
    void docenteSoloVeElReporteDeSusAlumnosYSoloDeSusSecciones() {
        publicar(ANA, practica, 14, "docente", false);
        // nota de Ana en la sección 20, que es de otro docente
        memoria.notaAntigua(ANA, 20L, "Práctica B", 18, LocalDateTime.now());

        var delDocente = servicio.reporteDe(ANA, "docente", false);
        assertEquals(1, delDocente.cursos().size());
        assertEquals(10L, delDocente.cursos().get(0).seccionId());
        assertEquals(14.0, delDocente.promedioGeneral());
        assertEquals("Ana Torres", delDocente.nombreEstudiante());

        assertEquals(2, servicio.reporteDe(ANA, "admin", true).cursos().size());
        assertEquals(2, servicio.reporteDe(ANA).cursos().size());

        // Ana no está en ninguna sección de 'otro' según Matrícula, ni existe el estudiante 999
        assertThrows(AccesoDenegadoException.class, () -> servicio.reporteDe(ANA, "otro", false));
        assertThrows(AccesoDenegadoException.class, () -> servicio.reporteDe("999", "docente", false));
    }

    @Test
    void docenteVeASuAlumnoAunqueNoTengaNotas() {
        var reporte = servicio.reporteDe("2021000002", "docente", false);
        assertTrue(reporte.cursos().isEmpty());
        assertEquals("Luis Mamani", reporte.nombreEstudiante());
    }

    @Test
    void reporteListadoYCorreccionUsanElNombreActualDeLaEvaluacion() {
        Nota nota = publicar(ANA, practica, 14, "docente", false);
        memoria.evaluacionRepo.guardar(new Evaluacion(practica.id(), 10L, "Práctica calificada 1", 30, null, "docente"));

        assertEquals("Práctica calificada 1", servicio.reporteDe(ANA).cursos().get(0).notas().get(0).evaluacion());
        assertEquals("Práctica calificada 1", servicio.notasDeSeccion(10L, "docente", false).get(0).evaluacion());

        servicio.corregir(new CorregirNotaComando(nota.id(), 16, "Revisión", "docente", false));
        assertEquals("Práctica calificada 1", eventos.get(eventos.size() - 1).evaluacion());
        assertTrue(auditoria.stream().anyMatch(a -> a.startsWith("NOTA_CORREGIDA|")
                && a.contains("Práctica calificada 1")));
    }

    @Test
    void corregirCambiaElValorAuditaYNotificaComoCorreccion() {
        Nota original = publicar(ANA, practica, 10, "docente", false);
        Nota corregida = servicio.corregir(new CorregirNotaComando(original.id(), 15, "Error de digitación",
                "docente", false));

        assertEquals(1, memoria.notas.size());
        assertEquals(15.0, corregida.valor());
        assertTrue(corregida.corregida());
        assertEquals("docente", corregida.corregidoPor());
        assertEquals("docente", corregida.publicadoPor());
        assertTrue(auditoria.stream().anyMatch(a -> a.startsWith("NOTA_CORREGIDA|")
                && a.contains("10.0 -> 15.0") && a.contains("Error de digitación")));
        NotaPublicadaEvento evento = eventos.get(eventos.size() - 1);
        assertTrue(evento.correccion());
        assertEquals(15.0, evento.nota());
        assertTrue(servicio.reporteDe(ANA).cursos().get(0).notas().get(0).corregida());
    }

    @Test
    void corregirExigeMotivoValorDistintoYSerDocenteDeLaSeccion() {
        Nota n = publicar(ANA, practica, 10, "docente", false);
        assertThrows(ReglaNegocioException.class,
                () -> servicio.corregir(new CorregirNotaComando(n.id(), 15, " ", "docente", false)));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.corregir(new CorregirNotaComando(n.id(), 10, "sin cambio", "docente", false)));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.corregir(new CorregirNotaComando(n.id(), 25, "fuera de escala", "docente", false)));
        assertThrows(AccesoDenegadoException.class,
                () -> servicio.corregir(new CorregirNotaComando(n.id(), 15, "ajeno", "otro", false)));
        assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.corregir(new CorregirNotaComando(999L, 15, "no existe", "docente", false)));
        servicio.corregir(new CorregirNotaComando(n.id(), 12, "Revisión del examen", "admin", true));
        assertEquals(12.0, memoria.notas.get(n.id()).valor());
    }

    @Test
    void docenteDeLaSeccionVeTodasSusNotasYOtroDocenteNo() {
        publicar(ANA, practica, 14, "docente", false);
        publicar("2021000002", practica, 12, "admin", true);
        assertEquals(2, servicio.notasDeSeccion(10L, "docente", false).size());
        assertEquals(2, servicio.notasDeSeccion(10L, "admin", true).size());
        assertThrows(AccesoDenegadoException.class, () -> servicio.notasDeSeccion(10L, "otro", false));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.notasDeSeccion(99L, "admin", true));
    }

    @Test
    void notasAntiguasSinEvaluacionUsanPromedioSimpleYNoAlteranElPonderado() {
        LocalDateTime ayer = LocalDateTime.now().minusDays(1);
        memoria.notaAntigua(ANA, 10L, "PC antigua", 10, ayer);
        memoria.notaAntigua(ANA, 10L, "PC antigua 2", 16, ayer);
        var soloAntiguas = servicio.reporteDe(ANA).cursos().get(0);
        assertEquals(13.0, soloAntiguas.promedio());
        assertEquals(0.0, soloAntiguas.pesoEvaluado());
        assertNull(soloAntiguas.notas().get(0).peso());

        publicar(ANA, practica, 18, "docente", false);
        assertEquals(18.0, servicio.reporteDe(ANA).cursos().get(0).promedio());
    }
}
