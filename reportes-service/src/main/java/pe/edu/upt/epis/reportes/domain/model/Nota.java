package pe.edu.upt.epis.reportes.domain.model;

import java.time.LocalDateTime;

/**
 * Nota de un estudiante en una evaluación; conserva los datos de curso y sección vigentes al publicarla.
 * evaluacionId es null solo en notas antiguas, anteriores a las evaluaciones, que la migración no pudo enlazar.
 * fechaCorreccion y corregidoPor quedan en null mientras la nota no se haya corregido.
 */
public record Nota(Long id, String codigoEstudiante, String nombreEstudiante, Long matriculaId, Long seccionId,
                   String codigoCurso, String nombreCurso, String codigoSeccion, String periodo,
                   Long evaluacionId, String evaluacion, double valor, LocalDateTime fecha, String publicadoPor,
                   LocalDateTime fechaCorreccion, String corregidoPor) {

    public boolean corregida() {
        return fechaCorreccion != null;
    }

    /** Copia de la nota con el nuevo valor y los datos de quién y cuándo la corrigió. */
    public Nota corregir(double nuevoValor, String usuario, LocalDateTime ahora) {
        return new Nota(id, codigoEstudiante, nombreEstudiante, matriculaId, seccionId, codigoCurso, nombreCurso,
                codigoSeccion, periodo, evaluacionId, evaluacion, nuevoValor, fecha, publicadoPor, ahora, usuario);
    }

    /** Copia de la nota enlazada a una evaluación y con su nombre actual. */
    public Nota conEvaluacion(Evaluacion e) {
        return new Nota(id, codigoEstudiante, nombreEstudiante, matriculaId, seccionId, codigoCurso, nombreCurso,
                codigoSeccion, periodo, e.id(), e.nombre(), valor, fecha, publicadoPor, fechaCorreccion, corregidoPor);
    }
}
