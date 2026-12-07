package pe.edu.upt.epis.reportes.application.service;

import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.domain.model.EscalaVigesimal;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.ReglasEvaluacion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Enlaza las notas publicadas antes de que existieran las evaluaciones (solo tenían el nombre como texto).
 * Por cada sección crea una evaluación por cada nombre distinto, repartiendo en partes iguales el peso que
 * quede libre, y enlaza cada nota a la suya. No borra nada: si un estudiante tenía dos notas con el mismo nombre,
 * se enlaza la más reciente y la otra queda como histórica (visible en el reporte, fuera del promedio).
 * Es idempotente: si no hay notas antiguas no hace nada.
 */
public class MigracionNotasHistoricas {

    static final String AUTOR = "migracion";

    private final NotaRepositoryPort notas;
    private final EvaluacionRepositoryPort evaluaciones;

    public MigracionNotasHistoricas(NotaRepositoryPort notas, EvaluacionRepositoryPort evaluaciones) {
        this.notas = notas;
        this.evaluaciones = evaluaciones;
    }

    public record Resultado(int evaluacionesCreadas, int notasEnlazadas, int notasSinEnlazar) {
    }

    public Resultado ejecutar() {
        Map<Long, List<Nota>> porSeccion = new LinkedHashMap<>();
        notas.sinEvaluacion().forEach(n -> porSeccion.computeIfAbsent(n.seccionId(), k -> new ArrayList<>()).add(n));
        int creadas = 0;
        int enlazadas = 0;
        int sinEnlazar = 0;
        for (var entrada : porSeccion.entrySet()) {
            Map<String, Evaluacion> porNombre = new LinkedHashMap<>();
            List<Evaluacion> existentes = evaluaciones.porSeccion(entrada.getKey());
            existentes.forEach(e -> porNombre.put(clave(e.nombre()), e));
            creadas += crearFaltantes(entrada.getKey(), entrada.getValue(), existentes, porNombre);
            for (Nota n : entrada.getValue()) {
                Evaluacion e = porNombre.get(clave(n.evaluacion()));
                if (e == null || notas.existe(n.codigoEstudiante(), e.id())) {
                    sinEnlazar++;
                } else {
                    notas.guardar(n.conEvaluacion(e));
                    enlazadas++;
                }
            }
        }
        return new Resultado(creadas, enlazadas, sinEnlazar);
    }

    private int crearFaltantes(Long seccionId, List<Nota> antiguas, List<Evaluacion> existentes,
                               Map<String, Evaluacion> porNombre) {
        Map<String, String> nuevos = new LinkedHashMap<>();
        antiguas.forEach(n -> {
            if (!porNombre.containsKey(clave(n.evaluacion()))) {
                nuevos.putIfAbsent(clave(n.evaluacion()), n.evaluacion().trim());
            }
        });
        double disponible = ReglasEvaluacion.PESO_TOTAL - existentes.stream().mapToDouble(Evaluacion::peso).sum();
        int cantidad = nuevos.size();
        double base = cantidad == 0 ? 0 : Math.floor(disponible / cantidad * 100) / 100;
        if (base <= 0) {
            return 0;
        }
        int i = 0;
        for (var nuevo : nuevos.entrySet()) {
            double peso = ++i < cantidad ? base : EscalaVigesimal.redondear(disponible - base * (cantidad - 1));
            porNombre.put(nuevo.getKey(),
                    evaluaciones.guardar(new Evaluacion(null, seccionId, nuevo.getValue(), peso, null, AUTOR)));
        }
        return cantidad;
    }

    private static String clave(String nombre) {
        return nombre == null ? "" : nombre.trim().toLowerCase(Locale.ROOT);
    }
}
