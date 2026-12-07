package pe.edu.upt.epis.auditoria.infrastructure.adapter.out.persistence;

import java.util.Map;
import java.util.LinkedHashMap;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.auditoria.application.port.out.AuditoriaRepositoryPort;
import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;

import java.util.List;

@Component
class AuditoriaPersistenceAdapter implements AuditoriaRepositoryPort {

    private final AuditoriaJpaRepository jpa;

    AuditoriaPersistenceAdapter(AuditoriaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public RegistroAuditoria guardar(RegistroAuditoria r) {
        AuditoriaEntity e = new AuditoriaEntity();
        e.id = r.id();
        e.servicio = r.servicio();
        e.accion = r.accion();
        e.usuario = r.usuario();
        e.detalle = r.detalle();
        e.fecha = r.fecha();
        return aDominio(jpa.save(e));
    }

    @Override
    public List<RegistroAuditoria> buscar(String servicio, String usuario, String accion, int limite) {
        return jpa.buscar(servicio, usuario, accion, PageRequest.of(0, limite)).stream()
                .map(AuditoriaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    @Override
    public long contarDesde(LocalDateTime desde) {
        return jpa.countByFechaGreaterThanEqual(desde);
    }

    @Override
    public Map<String, Long> contarPorServicio() {
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (Object[] fila : jpa.contarPorServicio()) {
            conteo.put((String) fila[0], (Long) fila[1]);
        }
        return conteo;
    }

    private static RegistroAuditoria aDominio(AuditoriaEntity e) {
        return new RegistroAuditoria(e.id, e.servicio, e.accion, e.usuario, e.detalle, e.fecha);
    }
}
