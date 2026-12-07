package pe.edu.upt.epis.reportes.application.port.out;

import pe.edu.upt.epis.reportes.domain.model.Nota;

import java.util.List;
import java.util.Optional;

public interface NotaRepositoryPort {

    Nota guardar(Nota nota);

    Optional<Nota> buscar(Long id);

    List<Nota> porEstudiante(String codigoEstudiante);

    List<Nota> porSeccion(Long seccionId);

    /** true si el estudiante ya tiene nota en esa evaluación. */
    boolean existe(String codigoEstudiante, Long evaluacionId);

    long contarPorEvaluacion(Long evaluacionId);

    /** Notas antiguas sin evaluación enlazada, de la más reciente a la más antigua. */
    List<Nota> sinEvaluacion();

    long contar();

    long contarCorregidas();

    /** Notas con valor mayor o igual que minimo. */
    long contarDesde(double minimo);

    /** Estudiantes distintos con al menos una nota. */
    long contarEstudiantes();
}
