package pe.edu.upt.epis.notificaciones.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.edu.upt.epis.notificaciones.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.CodigoVinculacionRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.notificaciones.application.port.out.HistorialRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.port.out.IaPort;
import pe.edu.upt.epis.notificaciones.application.port.out.TelegramPort;
import pe.edu.upt.epis.notificaciones.application.port.out.VinculoRepositoryPort;
import pe.edu.upt.epis.notificaciones.application.service.NotificacionService;

import java.time.Clock;

@Configuration
class NotificacionesBeanConfig {

    @Bean
    NotificacionService notificacionService(VinculoRepositoryPort vinculos, CodigoVinculacionRepositoryPort codigos,
                                            HistorialRepositoryPort historial, TelegramPort telegram, IaPort ia,
                                            AuditoriaPort auditoria, EstudiantesPort estudiantes) {
        return new NotificacionService(vinculos, codigos, historial, telegram, ia, auditoria, estudiantes,
                Clock.systemDefaultZone());
    }
}
