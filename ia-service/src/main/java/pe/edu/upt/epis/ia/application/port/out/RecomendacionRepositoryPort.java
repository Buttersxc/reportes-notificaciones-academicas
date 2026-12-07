package pe.edu.upt.epis.ia.application.port.out;

import pe.edu.upt.epis.ia.domain.model.Recomendacion;

import java.util.List;
import java.util.Map;

public interface RecomendacionRepositoryPort {

    Recomendacion guardar(Recomendacion recomendacion);

    List<Recomendacion> porEstudiante(String codigoEstudiante);

    /** Cantidad de recomendaciones por generadaPor (proveedor de IA o REGLAS). */
    Map<String, Long> contarPorOrigen();
}
