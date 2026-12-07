package pe.edu.upt.epis.reportes.application.port.in;

import pe.edu.upt.epis.reportes.domain.model.Evaluacion;

import java.time.LocalDate;
import java.util.List;

/** Evaluaciones de una sección: las define el docente a cargo (o el administrador). */
public interface GestionarEvaluacionesUseCase {

    Evaluacion crear(Long seccionId, DatosEvaluacion datos, String usuario, boolean administrador);

    Evaluacion actualizar(Long id, DatosEvaluacion datos, String usuario, boolean administrador);

    /** Solo si la evaluación todavía no tiene notas registradas. */
    void eliminar(Long id, String usuario, boolean administrador);

    List<Evaluacion> listar(Long seccionId);

    record DatosEvaluacion(String nombre, double peso, LocalDate fecha) {
    }
}
