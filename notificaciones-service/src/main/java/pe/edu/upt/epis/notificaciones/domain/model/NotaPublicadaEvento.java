package pe.edu.upt.epis.notificaciones.domain.model;

/** Nota publicada (o corregida, si correccion = true) que llega desde el MS Reportes de Notas. */
public record NotaPublicadaEvento(String codigoEstudiante, String nombreEstudiante, String codigoCurso,
                                  String nombreCurso, String seccion, String periodo, String evaluacion,
                                  double nota, double promedioCurso, int evaluacionesRegistradas,
                                  boolean correccion) {
}
