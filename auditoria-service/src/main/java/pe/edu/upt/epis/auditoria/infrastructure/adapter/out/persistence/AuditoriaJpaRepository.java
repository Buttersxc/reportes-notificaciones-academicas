package pe.edu.upt.epis.auditoria.infrastructure.adapter.out.persistence;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

interface AuditoriaJpaRepository extends JpaRepository<AuditoriaEntity, Long> {

    @Query("""
            select a from AuditoriaEntity a
            where (:servicio is null or a.servicio = :servicio)
              and (:usuario is null or a.usuario = :usuario)
              and (:accion is null or a.accion = :accion)
            order by a.fecha desc, a.id desc
            """)
    List<AuditoriaEntity> buscar(@Param("servicio") String servicio, @Param("usuario") String usuario,
                                 @Param("accion") String accion, Pageable pagina);

    long countByFechaGreaterThanEqual(LocalDateTime desde);

    @Query("select a.servicio, count(a) from AuditoriaEntity a group by a.servicio order by a.servicio")
    List<Object[]> contarPorServicio();
}
