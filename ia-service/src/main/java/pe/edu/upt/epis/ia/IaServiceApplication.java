package pe.edu.upt.epis.ia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.edu.upt.epis.common.security.EnableSeguridadAcademica;

@SpringBootApplication
@EnableSeguridadAcademica
public class IaServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(IaServiceApplication.class, args);
    }
}
