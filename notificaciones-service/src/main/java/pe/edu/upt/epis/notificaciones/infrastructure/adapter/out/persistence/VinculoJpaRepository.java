package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

interface VinculoJpaRepository extends JpaRepository<VinculoEntity, Long> {

    Optional<VinculoEntity> findByCodigoEstudiante(String codigoEstudiante);

    long countByActivoTrue();
}
