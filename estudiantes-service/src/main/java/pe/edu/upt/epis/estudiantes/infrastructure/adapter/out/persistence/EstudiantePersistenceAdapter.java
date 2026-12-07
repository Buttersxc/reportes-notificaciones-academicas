package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.estudiantes.application.port.out.EstudianteRepositoryPort;
import pe.edu.upt.epis.estudiantes.domain.model.Estudiante;

import java.util.List;
import java.util.Optional;

@Component
class EstudiantePersistenceAdapter implements EstudianteRepositoryPort {

    private final EstudianteJpaRepository jpa;

    EstudiantePersistenceAdapter(EstudianteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Estudiante guardar(Estudiante e) {
        EstudianteEntity entidad = new EstudianteEntity();
        entidad.id = e.id();
        entidad.codigo = e.codigo();
        entidad.nombres = e.nombres();
        entidad.apellidos = e.apellidos();
        return aDominio(jpa.save(entidad));
    }

    @Override
    public Optional<Estudiante> buscarPorCodigo(String codigo) {
        return jpa.findByCodigo(codigo).map(EstudiantePersistenceAdapter::aDominio);
    }

    @Override
    public Optional<Estudiante> buscarPorId(Long id) {
        return jpa.findById(id).map(EstudiantePersistenceAdapter::aDominio);
    }

    @Override
    public List<Estudiante> listar() {
        return jpa.findAll().stream().map(EstudiantePersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    private static Estudiante aDominio(EstudianteEntity e) {
        return new Estudiante(e.id, e.codigo, e.nombres, e.apellidos);
    }
}
