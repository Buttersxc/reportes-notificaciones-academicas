package pe.edu.upt.epis.estudiantes.application.port.in;

import pe.edu.upt.epis.estudiantes.domain.model.Curso;
import pe.edu.upt.epis.estudiantes.domain.model.Seccion;

import java.util.List;

/** Oferta académica: cursos y sus secciones. */
public interface GestionarOfertaUseCase {

    Curso crearCurso(String codigo, String nombre, String usuario);

    List<Curso> listarCursos();

    /** El docente debe existir en el MS Usuarios con el rol DOCENTE y estar activo. */
    Seccion crearSeccion(Long cursoId, String codigo, String periodo, String docente, String usuario);

    /** Cambia el docente a cargo (por ejemplo, si el anterior se desactivó o se eliminó). */
    Seccion asignarDocente(Long seccionId, String docente, String usuario);

    List<Seccion> listarSecciones(Long cursoId);

    /** Sección con su docente (la usa el MS Reportes para autorizar evaluaciones y correcciones). */
    Seccion buscarSeccion(Long id);
}
