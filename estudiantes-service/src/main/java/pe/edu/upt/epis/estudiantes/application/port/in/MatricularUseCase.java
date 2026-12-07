package pe.edu.upt.epis.estudiantes.application.port.in;

import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;

import java.util.List;

public interface MatricularUseCase {

    MatriculaDetalle matricular(String codigoEstudiante, Long seccionId, String usuario);

    /**
     * Estudiantes matriculados en la sección, ordenados por nombre. Solo los ve el docente a cargo de ella o el
     * administrador.
     */
    List<MatriculaDetalle> alumnosDe(Long seccionId, String usuario, boolean administrador);
}
