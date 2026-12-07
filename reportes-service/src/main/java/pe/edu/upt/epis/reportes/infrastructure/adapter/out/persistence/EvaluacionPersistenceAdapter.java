package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;

import java.util.List;
import java.util.Optional;

@Component
class EvaluacionPersistenceAdapter implements EvaluacionRepositoryPort {

    private final EvaluacionJpaRepository jpa;

    EvaluacionPersistenceAdapter(EvaluacionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Evaluacion guardar(Evaluacion ev) {
        EvaluacionEntity e = new EvaluacionEntity();
        e.id = ev.id();
        e.seccionId = ev.seccionId();
        e.nombre = ev.nombre();
        e.peso = ev.peso();
        e.fecha = ev.fecha();
        e.creadaPor = ev.creadaPor();
        return aDominio(jpa.save(e));
    }

    @Override
    public Optional<Evaluacion> buscar(Long id) {
        return jpa.findById(id).map(EvaluacionPersistenceAdapter::aDominio);
    }

    @Override
    public List<Evaluacion> porSeccion(Long seccionId) {
        return jpa.findBySeccionIdOrderByIdAsc(seccionId).stream()
                .map(EvaluacionPersistenceAdapter::aDominio).toList();
    }

    @Override
    public void eliminar(Long id) {
        jpa.deleteById(id);
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    private static Evaluacion aDominio(EvaluacionEntity e) {
        return new Evaluacion(e.id, e.seccionId, e.nombre, e.peso, e.fecha, e.creadaPor);
    }
}
