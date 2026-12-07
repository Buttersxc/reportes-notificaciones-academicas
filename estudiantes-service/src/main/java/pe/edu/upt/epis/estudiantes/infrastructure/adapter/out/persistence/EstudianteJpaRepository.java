package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface EstudianteJpaRepository extends JpaRepository<EstudianteEntity, Long> {

    Optional<EstudianteEntity> findByCodigo(String codigo);
}
