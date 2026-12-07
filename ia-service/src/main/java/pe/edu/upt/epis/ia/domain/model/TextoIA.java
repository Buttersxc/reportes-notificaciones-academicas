package pe.edu.upt.epis.ia.domain.model;

/** Los tres textos que pide el flujo: resumen del desempeño, recomendación de estudio y refuerzo. */
public record TextoIA(String resumenDesempeno, String recomendacionEstudio, String sugerenciaRefuerzo) {
}
