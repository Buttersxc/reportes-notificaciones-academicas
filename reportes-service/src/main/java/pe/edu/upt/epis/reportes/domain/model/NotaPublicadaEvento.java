package pe.edu.upt.epis.reportes.domain.model;

/**
 * Evento que dispara la notificación por Telegram (pasos 1 a 3 del flujo ya resueltos).
 * correccion = true cuando el docente corrigió una nota ya publicada.
 */
public record NotaPublicadaEvento(String codigoEstudiante, String nombreEstudiante, String codigoCurso,
                                  String nombreCurso, String seccion, String periodo, String evaluacion,
                                  double nota, double promedioCurso, int evaluacionesRegistradas,
                                  boolean correccion) {
}
