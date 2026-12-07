package pe.edu.upt.epis.estudiantes.application.port.out;

import pe.edu.upt.epis.estudiantes.domain.model.CuentaUsuario;

import java.util.Optional;

/** Consulta al MS Usuarios. Si no responde lanza ServicioNoDisponibleException. */
public interface UsuariosPort {

    Optional<CuentaUsuario> buscar(String username);
}
