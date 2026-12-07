package pe.edu.upt.epis.common.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;

import java.util.Map;
import java.util.stream.Collectors;

/** Traduce excepciones del dominio a respuestas HTTP uniformes: {"error": "..."}. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    ResponseEntity<Map<String, String>> noEncontrado(RecursoNoEncontradoException e) {
        return respuesta(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<Map<String, String>> reglaNegocio(ReglaNegocioException e) {
        return respuesta(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
    }

    @ExceptionHandler(AccesoDenegadoException.class)
    ResponseEntity<Map<String, String>> accesoDenegado(AccesoDenegadoException e) {
        return respuesta(HttpStatus.FORBIDDEN, e.getMessage());
    }

    /** Rol sin permiso (@PreAuthorize): 403 con el mismo formato que el resto de errores. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Map<String, String>> sinPermiso() {
        return respuesta(HttpStatus.FORBIDDEN, "No tienes permiso para esta operación");
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    ResponseEntity<Map<String, String>> servicioNoDisponible(ServicioNoDisponibleException e) {
        return respuesta(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException e) {
        String detalle = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return respuesta(HttpStatus.BAD_REQUEST, detalle);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> cuerpoInvalido() {
        return respuesta(HttpStatus.BAD_REQUEST, "Cuerpo de la solicitud inválido");
    }

    private static ResponseEntity<Map<String, String>> respuesta(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("error", mensaje));
    }
}
