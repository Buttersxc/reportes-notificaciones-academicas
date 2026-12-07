package pe.edu.upt.epis.reportes.domain.model;

import pe.edu.upt.epis.common.exception.ReglaNegocioException;

import java.util.List;

/** Reglas de las evaluaciones de una sección: peso entre 0 y 100, nombre único y pesos que no superan el 100 %. */
public final class ReglasEvaluacion {

    public static final double PESO_TOTAL = 100;
    private static final double TOLERANCIA = 0.0001;

    private ReglasEvaluacion() {
    }

    /**
     * Valida una evaluación nueva o editada frente a las demás de su sección.
     *
     * @param otras evaluaciones de la sección sin contar la que se valida
     */
    public static void validar(String nombre, double peso, List<Evaluacion> otras) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("La evaluación necesita un nombre");
        }
        if (peso <= 0 || peso > PESO_TOTAL) {
            throw new ReglaNegocioException("El peso debe ser mayor que 0 y como máximo 100 %");
        }
        boolean repetido = otras.stream().anyMatch(e -> e.nombre().trim().equalsIgnoreCase(nombre.trim()));
        if (repetido) {
            throw new ReglaNegocioException("Ya existe la evaluación '" + nombre.trim() + "' en esta sección");
        }
        double usado = otras.stream().mapToDouble(Evaluacion::peso).sum();
        if (usado + peso > PESO_TOTAL + TOLERANCIA) {
            throw new ReglaNegocioException(String.format(
                    "Los pesos de la sección superarían el 100 %% (ya asignado: %.2f %%, disponible: %.2f %%)",
                    usado, PESO_TOTAL - usado));
        }
    }
}
