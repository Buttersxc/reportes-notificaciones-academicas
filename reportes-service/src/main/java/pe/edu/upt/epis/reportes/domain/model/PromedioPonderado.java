package pe.edu.upt.epis.reportes.domain.model;

import java.util.List;
import java.util.Map;

/**
 * Promedio de un estudiante en un curso, ponderado por el peso de cada evaluación.
 * Se calcula sobre lo ya evaluado: con un parcial de 30 % y una nota de 14, el promedio parcial es 14 y el avance 30 %.
 */
public final class PromedioPonderado {

    private PromedioPonderado() {
    }

    /**
     * @param notas notas del estudiante en una sección
     * @param pesos peso (%) de cada evaluación de esa sección, por id de evaluación
     * @return promedio ponderado redondeado a 2 decimales. Si ninguna nota tiene una evaluación con peso
     *         (solo notas antiguas no enlazadas), devuelve su promedio simple, como antes de las evaluaciones.
     */
    public static double calcular(List<Nota> notas, Map<Long, Double> pesos) {
        double suma = 0;
        double pesoTotal = 0;
        for (Nota n : notas) {
            Double peso = pesoDe(n, pesos);
            if (peso != null) {
                suma += n.valor() * peso;
                pesoTotal += peso;
            }
        }
        if (pesoTotal > 0) {
            return EscalaVigesimal.redondear(suma / pesoTotal);
        }
        return EscalaVigesimal.redondear(notas.stream().mapToDouble(Nota::valor).average().orElse(0));
    }

    /**
     * Cuántas notas entran en el promedio de {@link #calcular}: las de evaluaciones con peso o, si no hay ninguna
     * (solo notas antiguas), todas. Así el número que ve el estudiante coincide con el promedio.
     */
    public static int notasConsideradas(List<Nota> notas, Map<Long, Double> pesos) {
        long conPeso = notas.stream().filter(n -> pesoDe(n, pesos) != null).count();
        return (int) (conPeso > 0 ? conPeso : notas.size());
    }

    /** Porcentaje del curso que ya tiene nota (suma de pesos de las evaluaciones calificadas). */
    public static double pesoEvaluado(List<Nota> notas, Map<Long, Double> pesos) {
        return EscalaVigesimal.redondear(notas.stream()
                .map(Nota::evaluacionId).distinct()
                .map(id -> id == null ? null : pesos.get(id))
                .filter(p -> p != null)
                .mapToDouble(Double::doubleValue).sum());
    }

    private static Double pesoDe(Nota n, Map<Long, Double> pesos) {
        return n.evaluacionId() == null ? null : pesos.get(n.evaluacionId());
    }
}
