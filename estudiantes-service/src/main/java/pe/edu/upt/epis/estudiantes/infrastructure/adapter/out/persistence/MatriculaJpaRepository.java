package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface MatriculaJpaRepository extends JpaRepository<MatriculaEntity, Long> {

    boolean existsByEstudianteIdAndSeccionId(Long estudianteId, Long seccionId);

    List<MatriculaEntity> findByEstudianteId(Long estudianteId);

    List<MatriculaEntity> findBySeccionId(Long seccionId);
}
