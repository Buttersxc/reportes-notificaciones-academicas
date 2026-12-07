package pe.edu.upt.epis.reportes.application.service;

import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.domain.model.SeccionInfo;

/** Regla común: sobre una sección solo actúan el docente a cargo de ella y el administrador. */
public class AutorizacionSeccion {

    private final EstudiantesPort estudiantes;

    public AutorizacionSeccion(EstudiantesPort estudiantes) {
        this.estudiantes = estudiantes;
    }

    /**
     * Comprueba que la sección exista y que el usuario pueda gestionarla.
     *
     * @throws RecursoNoEncontradoException si la sección no existe
     * @throws AccesoDenegadoException      si el usuario no es su docente ni administrador
     */
    public SeccionInfo verificar(Long seccionId, String usuario, boolean administrador) {
        SeccionInfo seccion = estudiantes.buscarSeccion(seccionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la sección " + seccionId));
        if (!administrador && !usuario.equals(seccion.docente())) {
            throw new AccesoDenegadoException("Solo el docente de la sección o el administrador pueden hacerlo");
        }
        return seccion;
    }
}
