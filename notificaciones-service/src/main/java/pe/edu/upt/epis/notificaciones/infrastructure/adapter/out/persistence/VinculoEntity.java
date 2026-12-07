package pe.edu.upt.epis.notificaciones.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "vinculos_telegram")
class VinculoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "codigo_estudiante", nullable = false, unique = true, length = 20)
    String codigoEstudiante;

    @Column(name = "chat_id", nullable = false, length = 25)
    String chatId;

    @Column(nullable = false)
    boolean activo;

    @Column(nullable = false)
    LocalDateTime fecha;
}
