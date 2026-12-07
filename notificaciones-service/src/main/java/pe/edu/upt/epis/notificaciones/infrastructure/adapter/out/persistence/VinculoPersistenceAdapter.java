package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.notificaciones.application.port.out.VinculoRepositoryPort;
import pe.edu.upt.epis.notificaciones.domain.model.VinculoTelegram;

import java.util.List;
import java.util.Optional;

@Component
class VinculoPersistenceAdapter implements VinculoRepositoryPort {

    private final VinculoJpaRepository jpa;

    VinculoPersistenceAdapter(VinculoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public VinculoTelegram guardar(VinculoTelegram v) {
        VinculoEntity e = new VinculoEntity();
        e.id = v.id();
        e.codigoEstudiante = v.codigoEstudiante();
        e.chatId = v.chatId();
        e.activo = v.activo();
        e.fecha = v.fecha();
        return aDominio(jpa.save(e));
    }

    @Override
    public Optional<VinculoTelegram> buscarPorCodigo(String codigoEstudiante) {
        return jpa.findByCodigoEstudiante(codigoEstudiante).map(VinculoPersistenceAdapter::aDominio);
    }

    @Override
    public List<VinculoTelegram> listar() {
        return jpa.findAll().stream().map(VinculoPersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    @Override
    public long contarActivos() {
        return jpa.countByActivoTrue();
    }

    private static VinculoTelegram aDominio(VinculoEntity e) {
        return new VinculoTelegram(e.id, e.codigoEstudiante, e.chatId, e.activo, e.fecha);
    }
}
