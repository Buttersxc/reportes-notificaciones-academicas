package pe.edu.upt.epis.estudiantes.domain.model;

/** Estudiante identificado por su código de matrícula (ej. 2021000001). */
public record Estudiante(Long id, String codigo, String nombres, String apellidos) {

    public String nombreCompleto() {
        return nombres + " " + apellidos;
    }
}
