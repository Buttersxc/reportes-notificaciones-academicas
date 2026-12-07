package pe.edu.upt.epis.common.security;

import org.springframework.context.annotation.Import;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Se coloca en la clase principal de cada microservicio para activar JWT, roles y manejo de errores. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(SeguridadConfig.class)
public @interface EnableSeguridadAcademica {
}
