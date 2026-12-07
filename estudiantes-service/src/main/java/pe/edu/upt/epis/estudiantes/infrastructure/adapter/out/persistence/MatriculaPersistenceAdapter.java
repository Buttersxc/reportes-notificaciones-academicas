package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.estudiantes.application.port.out.MatriculaRepositoryPort;
import pe.edu.upt.epis.estudiantes.domain.model.Matricula;

import java.util.List;

@Component
class MatriculaPersistenceAdapter implements MatriculaRepositoryPort {

    private final MatriculaJpaRepository jpa;

    MatriculaPersistenceAdapter(MatriculaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Matricula guardar(Matricula m) {
        MatriculaEntity entidad = new MatriculaEntity();
        entidad.id = m.id();
        entidad.estudianteId = m.estudianteId();
        entidad.seccionId = m.seccionId();
        return aDominio(jpa.save(entidad));
    }

    @Override
    public boolean existe(Long estudianteId, Long seccionId) {
        return jpa.existsByEstudianteIdAndSeccionId(estudianteId, seccionId);
    }

    @Override
    public List<Matricula> porEstudiante(Long estudianteId) {
        return jpa.findByEstudianteId(estudianteId).stream().map(MatriculaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public List<Matricula> porSeccion(Long seccionId) {
        return jpa.findBySeccionId(seccionId).stream().map(MatriculaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contar() {
        return jpa.count();
    }

    private static Matricula aDominio(MatriculaEntity e) {
        return new Matricula(e.id, e.estudianteId, e.seccionId);
    }
}
