package pe.edu.upt.epis.usuarios.domain.model;

import pe.edu.upt.epis.common.exception.ReglaNegocioException;

import java.nio.charset.StandardCharsets;

/** Reglas de toda contraseña nueva: al crear el usuario, al restablecerla y al cambiarla. */
public final class PoliticaPassword {

    public static final int MINIMO = 8;
    /** BCrypt solo usa los primeros 72 bytes: una contraseña más larga se rechaza en lugar de recortarse. */
    public static final int MAXIMO_BYTES = 72;

    private PoliticaPassword() {
    }

    public static void validar(String password) {
        if (password == null || password.isBlank() || password.length() < MINIMO) {
            throw new ReglaNegocioException("La contraseña debe tener al menos " + MINIMO + " caracteres");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAXIMO_BYTES) {
            throw new ReglaNegocioException("La contraseña es demasiado larga (máximo " + MAXIMO_BYTES + " bytes)");
        }
    }
}
