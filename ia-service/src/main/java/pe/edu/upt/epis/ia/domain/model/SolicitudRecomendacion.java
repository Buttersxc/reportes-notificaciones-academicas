package pe.edu.upt.epis.ia.domain.model;

/** Datos mínimos del desempeño; no incluye datos personales para no enviarlos a un proveedor externo. */
public record SolicitudRecomendacion(String codigoEstudiante, String curso, String evaluacion, double nota,
                                     double promedioCurso, int evaluacionesRegistradas) {
}
