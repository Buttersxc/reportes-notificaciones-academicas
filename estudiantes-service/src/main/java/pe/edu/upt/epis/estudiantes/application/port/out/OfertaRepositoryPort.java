package pe.edu.upt.epis.estudiantes.application.port.out;

import pe.edu.upt.epis.estudiantes.domain.model.Curso;
import pe.edu.upt.epis.estudiantes.domain.model.Seccion;

import java.util.List;
import java.util.Optional;

public interface OfertaRepositoryPort {

    Curso guardarCurso(Curso curso);

    Optional<Curso> buscarCurso(Long id);

    boolean existeCursoPorCodigo(String codigo);

    List<Curso> listarCursos();

    Seccion guardarSeccion(Seccion seccion);

    Optional<Seccion> buscarSeccion(Long id);

    /** Si cursoId es null devuelve todas las secciones. */
    List<Seccion> listarSecciones(Long cursoId);

    long contarCursos();

    long contarSecciones();
}
