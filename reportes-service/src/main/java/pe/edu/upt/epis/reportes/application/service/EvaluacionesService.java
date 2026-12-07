package pe.edu.upt.epis.reportes.application.service;

import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.reportes.application.port.in.GestionarEvaluacionesUseCase;
import pe.edu.upt.epis.reportes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.ReglasEvaluacion;

import java.util.List;

/** Casos de uso de las evaluaciones de una sección (sin dependencias de framework). */
public class EvaluacionesService implements GestionarEvaluacionesUseCase {

    private final EvaluacionRepositoryPort evaluaciones;
    private final NotaRepositoryPort notas;
    private final AutorizacionSeccion autorizacion;
    private final AuditoriaPort auditoria;

    public EvaluacionesService(EvaluacionRepositoryPort evaluaciones, NotaRepositoryPort notas,
                               AutorizacionSeccion autorizacion, AuditoriaPort auditoria) {
        this.evaluaciones = evaluaciones;
        this.notas = notas;
        this.autorizacion = autorizacion;
        this.auditoria = auditoria;
    }

    @Override
    public Evaluacion crear(Long seccionId, DatosEvaluacion d, String usuario, boolean administrador) {
        autorizacion.verificar(seccionId, usuario, administrador);
        ReglasEvaluacion.validar(d.nombre(), d.peso(), evaluaciones.porSeccion(seccionId));
        Evaluacion nueva = evaluaciones.guardar(
                new Evaluacion(null, seccionId, d.nombre().trim(), d.peso(), d.fecha(), usuario));
        auditoria.registrar("EVALUACION_CREADA", usuario,
                "seccion=" + seccionId + " " + nueva.nombre() + " (" + nueva.peso() + " %)");
        return nueva;
    }

    @Override
    public Evaluacion actualizar(Long id, DatosEvaluacion d, String usuario, boolean administrador) {
        Evaluacion actual = buscar(id);
        autorizacion.verificar(actual.seccionId(), usuario, administrador);
        List<Evaluacion> otras = evaluaciones.porSeccion(actual.seccionId()).stream()
                .filter(e -> !e.id().equals(id)).toList();
        ReglasEvaluacion.validar(d.nombre(), d.peso(), otras);
        Evaluacion editada = evaluaciones.guardar(new Evaluacion(id, actual.seccionId(), d.nombre().trim(),
                d.peso(), d.fecha(), actual.creadaPor()));
        auditoria.registrar("EVALUACION_ACTUALIZADA", usuario, "id=" + id + " " + actual.nombre() + " ("
                + actual.peso() + " %) -> " + editada.nombre() + " (" + editada.peso() + " %)");
        return editada;
    }

    @Override
    public void eliminar(Long id, String usuario, boolean administrador) {
        Evaluacion actual = buscar(id);
        autorizacion.verificar(actual.seccionId(), usuario, administrador);
        long registradas = notas.contarPorEvaluacion(id);
        if (registradas > 0) {
            throw new ReglaNegocioException("La evaluación '" + actual.nombre() + "' ya tiene " + registradas
                    + " nota(s) registrada(s) y no se puede eliminar");
        }
        evaluaciones.eliminar(id);
        auditoria.registrar("EVALUACION_ELIMINADA", usuario, "id=" + id + " " + actual.nombre());
    }

    @Override
    public List<Evaluacion> listar(Long seccionId) {
        return evaluaciones.porSeccion(seccionId);
    }

    private Evaluacion buscar(Long id) {
        return evaluaciones.buscar(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la evaluación " + id));
    }
}
