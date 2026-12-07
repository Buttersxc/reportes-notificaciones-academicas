package pe.edu.upt.epis.ia.application.port.in;

import pe.edu.upt.epis.ia.domain.model.Recomendacion;
import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;

public interface GenerarRecomendacionUseCase {

    /** Paso 4 del flujo: generación de recomendación con IA. */
    Recomendacion generar(SolicitudRecomendacion solicitud, String usuario);
}
