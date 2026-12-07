package pe.edu.upt.epis.notificaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.edu.upt.epis.common.security.EnableSeguridadAcademica;

@SpringBootApplication
@EnableSeguridadAcademica
public class NotificacionesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificacionesServiceApplication.class, args);
    }
}
