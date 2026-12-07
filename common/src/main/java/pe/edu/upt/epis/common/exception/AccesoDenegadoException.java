package pe.edu.upt.epis.common.exception;

/** El usuario autenticado no puede realizar la operación sobre ese recurso (regla de negocio, no de rol). */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
