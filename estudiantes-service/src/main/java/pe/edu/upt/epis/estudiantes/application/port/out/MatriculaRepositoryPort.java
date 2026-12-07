package pe.edu.upt.epis.estudiantes.application.port.out;

import pe.edu.upt.epis.estudiantes.domain.model.Matricula;

import java.util.List;

public interface MatriculaRepositoryPort {

    Matricula guardar(Matricula matricula);

    boolean existe(Long estudianteId, Long seccionId);

    List<Matricula> porEstudiante(Long estudianteId);

    List<Matricula> porSeccion(Long seccionId);

    long contar();
}
