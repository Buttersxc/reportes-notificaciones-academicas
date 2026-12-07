package pe.edu.upt.epis.reportes.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.domain.model.Nota;

import java.util.List;
import java.util.Optional;

@Component
class NotaPersistenceAdapter implements NotaRepositoryPort {

    private final NotaJpaRepository jpa;

    NotaPersistenceAdapter(NotaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Nota guardar(Nota n) {
        NotaEntity e = new NotaEntity();
        e.id = n.id();
        e.codigoEstudiante = n.codigoEstudiante();
        e.nombreEstudiante = n.nombreEstudiante();
        e.matriculaId = n.matriculaId();
        e.seccionId = n.seccionId();
        e.codigoCurso = n.codigoCurso();
        e.nombreCurso = n.nombreCurso();
        e.codigoSeccion = n.codigoSeccion();
        e.periodo = n.periodo();
        e.evaluacionId = n.evaluacionId();
        e.evaluacion = n.evaluacion();
        e.valor = n.valor();
        e.fecha = n.fecha();
        e.publicadoPor = n.publicadoPor();
        e.fechaCorreccion = n.fechaCorreccion();
        e.corregidoPor = n.corregidoPor();
        return aDominio(jpa.save(e));
    }

    @Override
    public Optional<Nota> buscar(Long id) {
        return jpa.findById(id).map(NotaPersistenceAdapter::aDominio);
    }

    @Override
    public List<Nota> porEstudiante(String codigoEstudiante) {
        return jpa.findByCodigoEstudianteOrderByFechaAscIdAsc(codigoEstudiante).stream()
                .map(NotaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public List<Nota> porSeccion(Long seccionId) {
        return jpa.findBySeccionIdOrderByFechaAscIdAsc(seccionId).stream()
                .map(NotaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public boolean existe(String codigoEstudiante, Long evaluacionId) {
        return jpa.existsByCodigoEstudianteAndEvaluacionId(codigoEstudiante, evaluacionId);
    }

    @Override
    public long contarPorEvaluacion(Long evaluacionId) {
        return jpa.countByEvaluacionId(evaluacionId);
    }

    @Override
    public List<Nota> sinEvaluacion() {
        return jpa.findByEvaluacionIdIsNullOrderByFechaDescIdDesc().stream()
                .map(NotaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    @Override
    public long contarCorregidas() {
        return jpa.countByFechaCorreccionIsNotNull();
    }

    @Override
    public long contarDesde(double minimo) {
        return jpa.countByValorGreaterThanEqual(minimo);
    }

    @Override
    public long contarEstudiantes() {
        return jpa.contarEstudiantes();
    }

    private static Nota aDominio(NotaEntity e) {
        return new Nota(e.id, e.codigoEstudiante, e.nombreEstudiante, e.matriculaId, e.seccionId, e.codigoCurso,
                e.nombreCurso, e.codigoSeccion, e.periodo, e.evaluacionId, e.evaluacion, e.valor, e.fecha,
                e.publicadoPor, e.fechaCorreccion, e.corregidoPor);
    }
}
