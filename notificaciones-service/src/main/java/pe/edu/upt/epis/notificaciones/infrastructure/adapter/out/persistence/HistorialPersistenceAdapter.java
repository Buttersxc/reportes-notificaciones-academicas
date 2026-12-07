package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import pe.edu.upt.epis.notificaciones.domain.model.EstadoEnvio;
import java.util.Map;
import java.util.EnumMap;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.notificaciones.application.port.out.HistorialRepositoryPort;
import pe.edu.upt.epis.notificaciones.domain.model.HistorialEnvio;

import java.util.List;

@Component
class HistorialPersistenceAdapter implements HistorialRepositoryPort {

    @Override
    public Map<EstadoEnvio, Long> contarPorEstado() {
        Map<EstadoEnvio, Long> conteo = new EnumMap<>(EstadoEnvio.class);
        for (Object[] fila : jpa.contarPorEstado()) {
            conteo.put((EstadoEnvio) fila[0], (Long) fila[1]);
        }
        return conteo;
    }

    private static final int MAX_MENSAJE = 4000;
    private static final int MAX_DETALLE = 500;

    private final HistorialJpaRepository jpa;

    HistorialPersistenceAdapter(HistorialJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public HistorialEnvio guardar(HistorialEnvio h) {
        HistorialEntity e = new HistorialEntity();
        e.id = h.id();
        e.codigoEstudiante = h.codigoEstudiante();
        e.curso = h.curso();
        e.evaluacion = h.evaluacion();
        e.nota = h.nota();
        e.mensaje = recortar(h.mensaje(), MAX_MENSAJE);
        e.estado = h.estado();
        e.detalle = recortar(h.detalle(), MAX_DETALLE);
        e.fecha = h.fecha();
        return aDominio(jpa.save(e));
    }

    @Override
    public List<HistorialEnvio> porEstudiante(String codigoEstudiante) {
        return jpa.findByCodigoEstudianteOrderByFechaDescIdDesc(codigoEstudiante).stream()
                .map(HistorialPersistenceAdapter::aDominio).toList();
    }

    @Override
    public List<HistorialEnvio> ultimos(int limite) {
        return jpa.findAllByOrderByFechaDescIdDesc(PageRequest.of(0, limite)).stream()
                .map(HistorialPersistenceAdapter::aDominio).toList();
    }

    private static String recortar(String texto, int max) {
        return texto == null || texto.length() <= max ? texto : texto.substring(0, max);
    }

    private static HistorialEnvio aDominio(HistorialEntity e) {
        return new HistorialEnvio(e.id, e.codigoEstudiante, e.curso, e.evaluacion, e.nota, e.mensaje, e.estado,
                e.detalle, e.fecha);
    }
}
