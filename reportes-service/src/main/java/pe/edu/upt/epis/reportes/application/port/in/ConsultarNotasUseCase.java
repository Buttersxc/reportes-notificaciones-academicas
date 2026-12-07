package pe.edu.upt.epis.reportes.application.port.in;

import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.ReporteEstudiante;
import pe.edu.upt.epis.reportes.domain.model.ResumenNotas;

import java.util.List;

public interface ConsultarNotasUseCase {

    /** Reporte completo: el del propio estudiante. */
    ReporteEstudiante reporteDe(String codigoEstudiante);

    /**
     * Reporte pedido por el personal: el administrador ve todos los cursos; el docente solo los de sus secciones
     * y únicamente si el estudiante está matriculado en alguna de ellas.
     */
    ReporteEstudiante reporteDe(String codigoEstudiante, String usuario, boolean administrador);

    /** Todas las notas de la sección: solo para el docente a cargo de ella o el administrador. */
    List<Nota> notasDeSeccion(Long seccionId, String usuario, boolean administrador);

    /** Totales para el panel del administrador. */
    ResumenNotas resumen();
}
