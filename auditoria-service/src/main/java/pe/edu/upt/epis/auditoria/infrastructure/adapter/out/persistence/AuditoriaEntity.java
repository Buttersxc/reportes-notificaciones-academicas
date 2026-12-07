package pe.edu.upt.epis.auditoria.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "registros_auditoria", indexes = {
        @Index(name = "idx_auditoria_fecha", columnList = "fecha"),
        @Index(name = "idx_auditoria_servicio", columnList = "servicio")})
class AuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 50)
    String servicio;

    @Column(nullable = false, length = 60)
    String accion;

    @Column(nullable = false, length = 50)
    String usuario;

    @Column(length = 500)
    String detalle;

    @Column(nullable = false)
    LocalDateTime fecha;
}
