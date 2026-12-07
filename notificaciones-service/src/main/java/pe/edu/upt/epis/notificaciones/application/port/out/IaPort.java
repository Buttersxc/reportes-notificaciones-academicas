package pe.edu.upt.epis.notificaciones.application.port.out;

import pe.edu.upt.epis.notificaciones.domain.model.NotaPublicadaEvento;
import pe.edu.upt.epis.notificaciones.domain.model.RecomendacionIA;

import java.util.Optional;

public interface IaPort {

    /** Vacío si el MS IA Académica no está disponible: la nota se notifica igual, sin recomendación. */
    Optional<RecomendacionIA> recomendar(NotaPublicadaEvento evento);
}
