package pe.edu.upt.epis.ia.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface RecomendacionJpaRepository extends JpaRepository<RecomendacionEntity, Long> {

    List<RecomendacionEntity> findByCodigoEstudianteOrderByFechaDescIdDesc(String codigoEstudiante);

    @Query("select r.generadaPor, count(r) from RecomendacionEntity r group by r.generadaPor order by r.generadaPor")
    List<Object[]> contarPorOrigen();
}
