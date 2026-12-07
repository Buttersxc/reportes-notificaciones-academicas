package pe.edu.upt.epis.notificaciones.domain.model;

import java.time.LocalDateTime;

/**
 * Lo que el estudiante necesita para vincular su Telegram: el código, hasta cuándo vale y a qué bot enviarlo.
 * bot y enlace (https://t.me/bot?start=CODIGO) son null si no se conoce el bot; simulado indica que no hay bot real.
 */
public record InstruccionesVinculo(String codigo, LocalDateTime expira, boolean simulado, String bot, String enlace) {
}
