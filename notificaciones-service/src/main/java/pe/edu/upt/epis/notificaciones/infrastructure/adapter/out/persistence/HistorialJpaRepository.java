package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface HistorialJpaRepository extends JpaRepository<HistorialEntity, Long> {

    List<HistorialEntity> findByCodigoEstudianteOrderByFechaDescIdDesc(String codigoEstudiante);

    List<HistorialEntity> findAllByOrderByFechaDescIdDesc(Pageable pagina);

    @Query("select h.estado, count(h) from HistorialEntity h group by h.estado")
    List<Object[]> contarPorEstado();
}
