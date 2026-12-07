package pe.edu.upt.epis.ia;

import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.ia.application.service.RecomendacionService;
import pe.edu.upt.epis.ia.domain.model.Recomendacion;
import pe.edu.upt.epis.ia.domain.model.ReglasRecomendacion;
import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;
import pe.edu.upt.epis.ia.domain.model.TextoIA;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecomendacionServiceTest {

    private final List<Recomendacion> guardadas = new ArrayList<>();

    private RecomendacionService servicio(java.util.function.Function<SolicitudRecomendacion, Optional<TextoIA>> ia) {
        return new RecomendacionService(ia::apply, "OPENAI", new pe.edu.upt.epis.ia.application.port.out.RecomendacionRepositoryPort() {
            public Recomendacion guardar(Recomendacion r) {
                guardadas.add(r);
                return r;
            }

            public List<Recomendacion> porEstudiante(String codigo) {
                return guardadas;
            }

            public java.util.Map<String, Long> contarPorOrigen() {
                java.util.Map<String, Long> conteo = new java.util.TreeMap<>();
                guardadas.forEach(r -> conteo.merge(r.generadaPor(), 1L, Long::sum));
                return conteo;
            }
        }, (a, u, d) -> { });
    }

    private static SolicitudRecomendacion solicitud(double nota, double promedio) {
        return new SolicitudRecomendacion("2021000001", "Ingeniería de Software", "Examen", nota, promedio, 2);
    }

    @Test
    void usaLaIaCuandoResponde() {
        var r = servicio(s -> Optional.of(new TextoIA("resumen", "estudio", "refuerzo")))
                .generar(solicitud(15, 15), "svc");
        assertEquals("OPENAI", r.generadaPor());
        assertEquals("resumen", r.resumenDesempeno());
    }

    @Test
    void recurreAReglasSiLaIaNoResponde() {
        var r = servicio(s -> Optional.empty()).generar(solicitud(8, 8), "svc");
        assertEquals("REGLAS", r.generadaPor());
        assertTrue(r.resumenDesempeno().contains("riesgo"));
    }

    @Test
    void reglasSegunPromedio() {
        assertTrue(ReglasRecomendacion.aplicar(solicitud(19, 18)).resumenDesempeno().contains("sobresaliente"));
        assertTrue(ReglasRecomendacion.aplicar(solicitud(15, 15)).resumenDesempeno().contains("bueno"));
        assertTrue(ReglasRecomendacion.aplicar(solicitud(12, 12)).resumenDesempeno().contains("regular"));
    }
}
