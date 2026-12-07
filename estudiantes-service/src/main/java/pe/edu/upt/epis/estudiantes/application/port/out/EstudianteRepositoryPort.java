package pe.edu.upt.epis.estudiantes.application.port.out;

import pe.edu.upt.epis.estudiantes.domain.model.Estudiante;

import java.util.List;
import java.util.Optional;

public interface EstudianteRepositoryPort {

    Estudiante guardar(Estudiante estudiante);

    Optional<Estudiante> buscarPorCodigo(String codigo);

    Optional<Estudiante> buscarPorId(Long id);

    List<Estudiante> listar();

    long contar();
}
