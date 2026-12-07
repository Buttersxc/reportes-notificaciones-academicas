package pe.edu.upt.epis.reportes;

import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.reportes.application.service.MigracionNotasHistoricas;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.Nota;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MigracionNotasHistoricasTest {

    private static final LocalDateTime HACE_DOS_DIAS = LocalDateTime.now().minusDays(2);
    private static final LocalDateTime AYER = LocalDateTime.now().minusDays(1);

    private final EnMemoria memoria = new EnMemoria();
    private final MigracionNotasHistoricas migracion =
            new MigracionNotasHistoricas(memoria.notaRepo, memoria.evaluacionRepo);

    private List<Evaluacion> evaluacionesDe(Long seccionId) {
        return memoria.evaluacionRepo.porSeccion(seccionId);
    }

    @Test
    void creaUnaEvaluacionPorNombreRepartiendoElPesoYEnlazaLasNotas() {
        memoria.notaAntigua("2021000001", 10L, "Práctica 1", 14, AYER);
        memoria.notaAntigua("2021000002", 10L, "práctica 1 ", 12, AYER);
        memoria.notaAntigua("2021000001", 10L, "Examen", 16, AYER);
        memoria.notaAntigua("2021000001", 10L, "Proyecto", 18, AYER);

        var r = migracion.ejecutar();

        assertEquals(3, r.evaluacionesCreadas());
        assertEquals(4, r.notasEnlazadas());
        assertEquals(0, r.notasSinEnlazar());
        List<Double> pesos = evaluacionesDe(10L).stream().map(Evaluacion::peso).toList();
        assertEquals(List.of(33.33, 33.33, 33.34), pesos);
        assertEquals(100.0, pesos.stream().mapToDouble(Double::doubleValue).sum(), 0.0001);
        memoria.notas.values().forEach(n -> assertNotNull(n.evaluacionId()));
    }

    @Test
    void usaLasEvaluacionesExistentesYSoloRepartePesoLibre() {
        Evaluacion parcial = memoria.evaluacion(10L, "Parcial", 70);
        memoria.notaAntigua("2021000001", 10L, "parcial", 11, AYER);
        memoria.notaAntigua("2021000001", 10L, "Trabajo", 15, AYER);

        var r = migracion.ejecutar();

        assertEquals(1, r.evaluacionesCreadas());
        assertEquals(2, r.notasEnlazadas());
        var trabajo = evaluacionesDe(10L).stream().filter(e -> e.nombre().equals("Trabajo")).findFirst().orElseThrow();
        assertEquals(30.0, trabajo.peso());
        assertEquals(1, memoria.notaRepo.contarPorEvaluacion(parcial.id()));
    }

    @Test
    void conNotasRepetidasEnlazaLaMasRecienteYConservaLaOtra() {
        Nota antigua = memoria.notaAntigua("2021000001", 10L, "PC1", 8, HACE_DOS_DIAS);
        Nota reciente = memoria.notaAntigua("2021000001", 10L, "PC1", 13, AYER);

        var r = migracion.ejecutar();

        assertEquals(1, r.notasEnlazadas());
        assertEquals(1, r.notasSinEnlazar());
        assertNotNull(memoria.notas.get(reciente.id()).evaluacionId());
        assertNull(memoria.notas.get(antigua.id()).evaluacionId());
        assertEquals(2, memoria.notas.size());
    }

    @Test
    void sinPesoLibreNoCreaEvaluacionesYLasNotasQuedanComoHistoricas() {
        memoria.evaluacion(10L, "Final", 100);
        memoria.notaAntigua("2021000001", 10L, "PC1", 13, AYER);

        var r = migracion.ejecutar();

        assertEquals(0, r.evaluacionesCreadas());
        assertEquals(1, r.notasSinEnlazar());
        assertEquals(1, evaluacionesDe(10L).size());
    }

    @Test
    void esIdempotente() {
        memoria.notaAntigua("2021000001", 10L, "PC1", 13, AYER);
        migracion.ejecutar();
        var segunda = migracion.ejecutar();

        assertEquals(0, segunda.evaluacionesCreadas());
        assertEquals(0, segunda.notasEnlazadas());
        assertEquals(1, evaluacionesDe(10L).size());
    }
}
