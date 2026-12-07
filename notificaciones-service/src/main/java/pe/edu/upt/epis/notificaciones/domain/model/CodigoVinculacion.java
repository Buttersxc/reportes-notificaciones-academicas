package pe.edu.upt.epis.notificaciones.domain.model;

import java.time.LocalDateTime;

/** Código de un solo uso con el que el estudiante vincula su chat enviando /start CODIGO al bot. */
public record CodigoVinculacion(String codigo, String codigoEstudiante, LocalDateTime expira) {

    public boolean vencido(LocalDateTime ahora) {
        return !ahora.isBefore(expira);
    }
}
