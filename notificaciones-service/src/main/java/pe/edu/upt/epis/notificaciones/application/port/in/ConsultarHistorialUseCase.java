package pe.edu.upt.epis.notificaciones.application.port.in;

import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.ResumenNotificaciones;

import java.util.List;

public interface ConsultarHistorialUseCase {

    List<HistorialEnvio> deEstudiante(String codigoEstudiante);

    List<HistorialEnvio> ultimos(int limite);

    /** Totales para el panel del administrador. */
    ResumenNotificaciones resumen();
}
