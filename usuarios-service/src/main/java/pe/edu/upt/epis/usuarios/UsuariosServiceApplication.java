package pe.edu.upt.epis.usuarios;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import pe.edu.upt.epis.common.security.EnableSeguridadAcademica;

@SpringBootApplication
@EnableSeguridadAcademica
public class UsuariosServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UsuariosServiceApplication.class, args);
    }
}
