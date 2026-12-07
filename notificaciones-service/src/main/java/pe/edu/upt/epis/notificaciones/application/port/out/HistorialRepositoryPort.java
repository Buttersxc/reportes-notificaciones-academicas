package pe.edu.upt.epis.notificaciones.application.port.out;

import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;
import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;

import java.util.List;
import java.util.Map;

public interface HistorialRepositoryPort {

    HistorialEnvio guardar(HistorialEnvio envio);

    List<HistorialEnvio> porEstudiante(String codigoEstudiante);

    List<HistorialEnvio> ultimos(int limite);

    /** Envíos por estado; los estados sin envíos pueden faltar. */
    Map<EstadoEnvio, Long> contarPorEstado();
}
