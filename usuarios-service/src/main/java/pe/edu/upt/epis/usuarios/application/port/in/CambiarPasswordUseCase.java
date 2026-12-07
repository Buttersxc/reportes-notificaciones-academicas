package pe.edu.upt.epis.usuarios.application.port.in;

/** Cualquier usuario cambia su propia contraseña confirmando la actual. */
public interface CambiarPasswordUseCase {

    void cambiarPropia(String username, String passwordActual, String passwordNueva);
}
