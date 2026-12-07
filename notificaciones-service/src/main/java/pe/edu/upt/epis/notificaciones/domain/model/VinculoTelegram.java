package pe.edu.upt.epis.notificaciones.domain.model;

import java.time.LocalDateTime;

/** Relaciona el código de matrícula del estudiante con su chat de Telegram. */
public record VinculoTelegram(Long id, String codigoEstudiante, String chatId, boolean activo, LocalDateTime fecha) {

    public VinculoTelegram conActivo(boolean nuevoEstado) {
        return new VinculoTelegram(id, codigoEstudiante, chatId, nuevoEstado, fecha);
    }
}
