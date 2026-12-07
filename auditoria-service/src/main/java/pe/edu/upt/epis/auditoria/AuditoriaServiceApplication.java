package pe.edu.upt.epis.auditoria;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.edu.upt.epis.common.security.EnableSeguridadAcademica;

@SpringBootApplication
@EnableSeguridadAcademica
public class AuditoriaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuditoriaServiceApplication.class, args);
    }
}
