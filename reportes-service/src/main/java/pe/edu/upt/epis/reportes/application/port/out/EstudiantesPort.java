package pe.edu.upt.epis.reportes.application.port.out;

import pe.edu.upt.epis.reportes.domain.model.MatriculaInfo;
import pe.edu.upt.epis.reportes.domain.model.SeccionInfo;

import java.util.List;
import java.util.Optional;

/** Paso 2 del flujo: búsqueda del estudiante, su matrícula y la sección en el MS Estudiantes y Matrícula. */
public interface EstudiantesPort {

    Optional<MatriculaInfo> buscarMatricula(String codigoEstudiante, Long seccionId);

    /** Todas las matrículas del estudiante, cada una con el docente de su sección; vacía si no existe. */
    List<MatriculaInfo> matriculasDe(String codigoEstudiante);

    /** Sección con su docente a cargo; vacío si no existe. */
    Optional<SeccionInfo> buscarSeccion(Long seccionId);
}
