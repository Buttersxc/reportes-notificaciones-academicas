package pe.edu.upt.epis.ia.application.port.in;

import pe.edu.upt.epis.ia.domain.model.Recomendacion;
import pe.edu.upt.epis.ia.domain.model.ResumenRecomendaciones;

import java.util.List;

public interface ConsultarRecomendacionesUseCase {

    List<Recomendacion> deEstudiante(String codigoEstudiante);

    /** Totales para el panel del administrador. */
    ResumenRecomendaciones resumen();
}
