package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "codigos_vinculo_telegram")
class CodigoVinculacionEntity {

    @Id
    @Column(length = 16)
    String codigo;

    @Column(name = "codigo_estudiante", nullable = false, unique = true, length = 20)
    String codigoEstudiante;

    @Column(nullable = false)
    LocalDateTime expira;
}
