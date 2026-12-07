package pe.edu.upt.epis.reportes.application.service;

import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.reportes.application.port.in.ConsultarNotasUseCase;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase;
import pe.edu.upt.epis.reportes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotificacionPort;
import pe.edu.upt.epis.reportes.domain.model.EscalaVigesimal;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.MatriculaInfo;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.NotaDeReporte;
import pe.edu.upt.epis.reportes.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.reportes.domain.model.PromedioPonderado;
import pe.edu.upt.epis.reportes.domain.model.ReporteCurso;
import pe.edu.upt.epis.reportes.domain.model.ReporteEstudiante;
import pe.edu.upt.epis.reportes.domain.model.ResumenNotas;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Publicación, corrección y reportes de notas (pasos 1 a 3 del flujo; el paso 4 en adelante lo hace Notificaciones). */
public class NotasService implements PublicarNotaUseCase, ConsultarNotasUseCase {

    private static final int MOTIVO_MAXIMO = 200;

    private final NotaRepositoryPort notas;
    private final EvaluacionRepositoryPort evaluaciones;
    private final EstudiantesPort estudiantes;
    private final AutorizacionSeccion autorizacion;
    private final NotificacionPort notificaciones;
    private final AuditoriaPort auditoria;

    public NotasService(NotaRepositoryPort notas, EvaluacionRepositoryPort evaluaciones, EstudiantesPort estudiantes,
                        AutorizacionSeccion autorizacion, NotificacionPort notificaciones, AuditoriaPort auditoria) {
        this.notas = notas;
        this.evaluaciones = evaluaciones;
        this.estudiantes = estudiantes;
        this.autorizacion = autorizacion;
        this.notificaciones = notificaciones;
        this.auditoria = auditoria;
    }

    @Override
    public Nota publicar(PublicarNotaComando c) {
        validarEscala(c.valor());
        Evaluacion evaluacion = evaluaciones.buscar(c.evaluacionId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la evaluación " + c.evaluacionId()));
        MatriculaInfo m = estudiantes.buscarMatricula(c.codigoEstudiante(), evaluacion.seccionId())
                .orElseThrow(() -> new RecursoNoEncontradoException("El estudiante " + c.codigoEstudiante()
                        + " no está matriculado en la sección " + evaluacion.seccionId()));
        if (!c.administrador() && !c.usuario().equals(m.docente())) {
            throw new AccesoDenegadoException("Solo el docente de la sección puede publicar notas");
        }
        if (notas.existe(m.codigoEstudiante(), evaluacion.id())) {
            throw new ReglaNegocioException("El estudiante " + m.codigoEstudiante() + " ya tiene nota en '"
                    + evaluacion.nombre() + "'; si hay un error, corrígela");
        }
        Nota nota = notas.guardar(new Nota(null, m.codigoEstudiante(), m.nombreEstudiante(), m.matriculaId(),
                m.seccionId(), m.codigoCurso(), m.nombreCurso(), m.codigoSeccion(), m.periodo(),
                evaluacion.id(), evaluacion.nombre(), c.valor(), LocalDateTime.now(), c.usuario(), null, null));
        auditoria.registrar("NOTA_PUBLICADA", c.usuario(), m.codigoEstudiante() + " " + m.codigoCurso()
                + " " + evaluacion.nombre() + "=" + c.valor());
        notificar(nota, false);
        return nota;
    }

    @Override
    public Nota corregir(CorregirNotaComando c) {
        validarEscala(c.valor());
        if (c.motivo() == null || c.motivo().isBlank()) {
            throw new ReglaNegocioException("Indica el motivo de la corrección");
        }
        Nota guardada = notas.buscar(c.notaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la nota " + c.notaId()));
        autorizacion.verificar(guardada.seccionId(), c.usuario(), c.administrador());
        // El docente pudo renombrar la evaluación: auditoría y notificación usan el nombre vigente.
        Nota actual = conNombreVigente(List.of(guardada), guardada.seccionId()).get(0);
        if (Double.compare(actual.valor(), c.valor()) == 0) {
            throw new ReglaNegocioException("La nota ya tiene el valor " + c.valor());
        }
        String motivo = c.motivo().trim();
        motivo = motivo.substring(0, Math.min(motivo.length(), MOTIVO_MAXIMO));
        Nota corregida = notas.guardar(actual.corregir(c.valor(), c.usuario(), LocalDateTime.now()));
        auditoria.registrar("NOTA_CORREGIDA", c.usuario(), actual.codigoEstudiante() + " " + actual.codigoCurso()
                + " " + actual.evaluacion() + ": " + actual.valor() + " -> " + c.valor() + ". Motivo: " + motivo);
        notificar(corregida, true);
        return corregida;
    }

    private static void validarEscala(double valor) {
        if (!EscalaVigesimal.esValida(valor)) {
            throw new ReglaNegocioException("La nota debe estar entre 0 y 20");
        }
    }

    private void notificar(Nota nota, boolean correccion) {
        try {
            List<Nota> delCurso = notas.porEstudiante(nota.codigoEstudiante()).stream()
                    .filter(n -> n.seccionId().equals(nota.seccionId())).toList();
            Map<Long, Double> pesos = pesosDe(nota.seccionId());
            double promedio = PromedioPonderado.calcular(delCurso, pesos);
            notificaciones.notificarNota(new NotaPublicadaEvento(nota.codigoEstudiante(), nota.nombreEstudiante(),
                    nota.codigoCurso(), nota.nombreCurso(), nota.codigoSeccion(), nota.periodo(),
                    nota.evaluacion(), nota.valor(), promedio, PromedioPonderado.notasConsideradas(delCurso, pesos),
                    correccion));
        } catch (RuntimeException e) {
            // La nota ya está guardada: un fallo de notificación no debe deshacer la publicación.
            auditoria.registrar("NOTIFICACION_NO_SOLICITADA",
                    correccion ? nota.corregidoPor() : nota.publicadoPor(), e.getMessage());
        }
    }

    private Map<Long, Double> pesosDe(Long seccionId) {
        return evaluaciones.porSeccion(seccionId).stream()
                .collect(Collectors.toMap(Evaluacion::id, Evaluacion::peso));
    }

    @Override
    public ReporteEstudiante reporteDe(String codigoEstudiante) {
        return reporte(codigoEstudiante, seccionId -> true, null);
    }

    @Override
    public ReporteEstudiante reporteDe(String codigoEstudiante, String usuario, boolean administrador) {
        if (administrador) {
            return reporteDe(codigoEstudiante);
        }
        List<MatriculaInfo> suyas = estudiantes.matriculasDe(codigoEstudiante).stream()
                .filter(m -> usuario.equals(m.docente())).toList();
        if (suyas.isEmpty()) {
            throw new AccesoDenegadoException("Solo puedes consultar el reporte de los estudiantes de tus secciones");
        }
        Set<Long> secciones = suyas.stream().map(MatriculaInfo::seccionId).collect(Collectors.toSet());
        return reporte(codigoEstudiante, secciones::contains, suyas.get(0).nombreEstudiante());
    }

    /** Reporte con las notas de las secciones visibles; nombreConocido sirve si aún no tiene notas. */
    private ReporteEstudiante reporte(String codigoEstudiante, Predicate<Long> seccionVisible, String nombreConocido) {
        List<Nota> todas = notas.porEstudiante(codigoEstudiante).stream()
                .filter(n -> seccionVisible.test(n.seccionId())).toList();
        Map<Long, List<Nota>> porSeccion = new LinkedHashMap<>();
        todas.forEach(n -> porSeccion.computeIfAbsent(n.seccionId(), k -> new ArrayList<>()).add(n));
        List<ReporteCurso> cursos = porSeccion.entrySet().stream()
                .map(e -> reporteCurso(e.getValue(), evaluaciones.porSeccion(e.getKey()))).toList();
        double general = cursos.stream().mapToDouble(ReporteCurso::promedio).average().orElse(0);
        String nombre = nombreConocido != null || todas.isEmpty() ? nombreConocido : todas.get(0).nombreEstudiante();
        return new ReporteEstudiante(codigoEstudiante, nombre, cursos, EscalaVigesimal.redondear(general));
    }

    private static ReporteCurso reporteCurso(List<Nota> lista, List<Evaluacion> deLaSeccion) {
        Map<Long, Evaluacion> porId = deLaSeccion.stream()
                .collect(Collectors.toMap(Evaluacion::id, Function.identity()));
        Map<Long, Double> pesos = deLaSeccion.stream().collect(Collectors.toMap(Evaluacion::id, Evaluacion::peso));
        List<NotaDeReporte> lineas = lista.stream().map(n -> {
            Evaluacion e = n.evaluacionId() == null ? null : porId.get(n.evaluacionId());
            return new NotaDeReporte(n.id(), n.evaluacionId(), e == null ? n.evaluacion() : e.nombre(),
                    e == null ? null : e.peso(), n.valor(), n.fecha(), n.corregida());
        }).toList();
        Nota primera = lista.get(0);
        double promedio = PromedioPonderado.calcular(lista, pesos);
        String condicion = promedio >= EscalaVigesimal.APROBATORIA ? "APROBADO" : "DESAPROBADO";
        return new ReporteCurso(primera.seccionId(), primera.codigoCurso(), primera.nombreCurso(),
                primera.codigoSeccion(), primera.periodo(), lineas, promedio,
                PromedioPonderado.pesoEvaluado(lista, pesos), condicion);
    }

    @Override
    public List<Nota> notasDeSeccion(Long seccionId, String usuario, boolean administrador) {
        autorizacion.verificar(seccionId, usuario, administrador);
        return conNombreVigente(notas.porSeccion(seccionId), seccionId);
    }

    @Override
    public ResumenNotas resumen() {
        long total = notas.contar();
        long aprobatorias = notas.contarDesde(EscalaVigesimal.APROBATORIA);
        return new ResumenNotas(evaluaciones.contar(), total, notas.contarCorregidas(), aprobatorias,
                total - aprobatorias, notas.contarEstudiantes());
    }

    /** La nota guarda el nombre que tenía la evaluación al publicarse; se muestra el actual. */
    private List<Nota> conNombreVigente(List<Nota> lista, Long seccionId) {
        Map<Long, Evaluacion> porId = evaluaciones.porSeccion(seccionId).stream()
                .collect(Collectors.toMap(Evaluacion::id, Function.identity()));
        return lista.stream().map(n -> {
            Evaluacion e = n.evaluacionId() == null ? null : porId.get(n.evaluacionId());
            return e == null ? n : n.conEvaluacion(e);
        }).toList();
    }
}
