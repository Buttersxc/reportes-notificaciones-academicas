package pe.edu.upt.epis.ia.application.port.out;

import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;
import pe.edu.upt.epis.ia.domain.model.TextoIA;

import java.util.Optional;

public interface GeneradorIAPort {

    /** Devuelve vacío si no hay IA configurada o si esta no respondió (el servicio usa las reglas). */
    Optional<TextoIA> generar(SolicitudRecomendacion solicitud);
}
