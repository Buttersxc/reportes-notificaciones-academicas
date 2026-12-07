package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

interface CodigoVinculacionJpaRepository extends JpaRepository<CodigoVinculacionEntity, String> {

    @Modifying
    @Query("delete from CodigoVinculacionEntity c where c.codigoEstudiante = :codigoEstudiante")
    void eliminarDe(@Param("codigoEstudiante") String codigoEstudiante);

    @Modifying
    @Query("delete from CodigoVinculacionEntity c where c.expira <= :ahora")
    void eliminarVencidos(@Param("ahora") LocalDateTime ahora);
}
