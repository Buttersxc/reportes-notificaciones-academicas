package pe.edu.upt.epis.estudiantes.domain.model;

/** Sección de un curso en un periodo académico, a cargo de un docente (username). */
public record Seccion(Long id, Long cursoId, String codigo, String periodo, String docente) {

    public Seccion conDocente(String nuevoDocente) {
        return new Seccion(id, cursoId, codigo, periodo, nuevoDocente);
    }
}
