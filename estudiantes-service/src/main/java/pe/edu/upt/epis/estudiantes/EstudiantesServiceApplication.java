package pe.edu.upt.epis.estudiantes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.edu.upt.epis.common.security.EnableSeguridadAcademica;

@SpringBootApplication
@EnableSeguridadAcademica
public class EstudiantesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EstudiantesServiceApplication.class, args);
    }
}
