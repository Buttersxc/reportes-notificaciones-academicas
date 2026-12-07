package pe.edu.upt.epis.reportes.application.port.out;

import pe.edu.upt.epis.reportes.domain.model.Evaluacion;

import java.util.List;
import java.util.Optional;

public interface EvaluacionRepositoryPort {

    Evaluacion guardar(Evaluacion evaluacion);

    Optional<Evaluacion> buscar(Long id);

    List<Evaluacion> porSeccion(Long seccionId);

    void eliminar(Long id);

    long contar();
}
