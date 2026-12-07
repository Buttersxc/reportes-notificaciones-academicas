package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upt.epis.notificaciones.application.port.out.CodigoVinculacionRepositoryPort;
import pe.edu.upt.epis.notificaciones.domain.model.CodigoVinculacion;

import java.time.LocalDateTime;
import java.util.Optional;

@Component
class CodigoVinculacionPersistenceAdapter implements CodigoVinculacionRepositoryPort {

    private final CodigoVinculacionJpaRepository jpa;

    CodigoVinculacionPersistenceAdapter(CodigoVinculacionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public CodigoVinculacion guardar(CodigoVinculacion c) {
        jpa.eliminarDe(c.codigoEstudiante());
        jpa.flush();
        CodigoVinculacionEntity e = new CodigoVinculacionEntity();
        e.codigo = c.codigo();
        e.codigoEstudiante = c.codigoEstudiante();
        e.expira = c.expira();
        return aDominio(jpa.save(e));
    }

    @Override
    public Optional<CodigoVinculacion> buscar(String codigo) {
        return jpa.findById(codigo).map(CodigoVinculacionPersistenceAdapter::aDominio);
    }

    @Override
    @Transactional
    public void eliminar(String codigo) {
        jpa.deleteById(codigo);
    }

    @Override
    @Transactional
    public void eliminarVencidos(LocalDateTime ahora) {
        jpa.eliminarVencidos(ahora);
    }

    private static CodigoVinculacion aDominio(CodigoVinculacionEntity e) {
        return new CodigoVinculacion(e.codigo, e.codigoEstudiante, e.expira);
    }
}
