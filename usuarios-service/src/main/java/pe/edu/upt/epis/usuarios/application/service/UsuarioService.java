package pe.edu.upt.epis.usuarios.application.service;

import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.common.security.Rol;
import pe.edu.upt.epis.usuarios.application.port.in.AutenticarUseCase;
import pe.edu.upt.epis.usuarios.application.port.in.CambiarPasswordUseCase;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase;
import pe.edu.upt.epis.usuarios.application.port.in.InicializarAdministradorUseCase;
import pe.edu.upt.epis.usuarios.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.usuarios.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.usuarios.application.port.out.PasswordHasherPort;
import pe.edu.upt.epis.usuarios.application.port.out.TokenPort;
import pe.edu.upt.epis.usuarios.application.port.out.UsuarioRepositoryPort;
import pe.edu.upt.epis.usuarios.domain.exception.CredencialesInvalidasException;
import pe.edu.upt.epis.usuarios.domain.model.PoliticaPassword;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.List;
import java.util.Optional;

/**
 * Casos de uso de autenticación y gestión de usuarios (sin dependencias de framework).
 * Reglas que protegen el acceso al sistema: el administrador no se desactiva, elimina ni quita el rol a sí mismo,
 * y siempre queda al menos un administrador activo.
 */
public class UsuarioService implements AutenticarUseCase, GestionarUsuariosUseCase, CambiarPasswordUseCase,
        InicializarAdministradorUseCase {

    /** Actor que queda en la auditoría cuando el administrador inicial se crea al arrancar. */
    static final String ACTOR_ARRANQUE = "arranque";

    private final UsuarioRepositoryPort repositorio;
    private final PasswordHasherPort hasher;
    private final TokenPort tokens;
    private final AuditoriaPort auditoria;
    private final EstudiantesPort estudiantes;

    public UsuarioService(UsuarioRepositoryPort repositorio, PasswordHasherPort hasher,
                          TokenPort tokens, AuditoriaPort auditoria, EstudiantesPort estudiantes) {
        this.repositorio = repositorio;
        this.hasher = hasher;
        this.tokens = tokens;
        this.auditoria = auditoria;
        this.estudiantes = estudiantes;
    }

    @Override
    public ResultadoLogin login(String username, String password) {
        Usuario usuario = repositorio.buscarPorUsername(username)
                .filter(Usuario::activo)
                .filter(u -> hasher.coincide(password, u.passwordHash()))
                .orElseThrow(CredencialesInvalidasException::new);
        auditoria.registrar("LOGIN", username, "Inicio de sesión como " + usuario.rol());
        return new ResultadoLogin(tokens.generar(usuario), usuario);
    }

    @Override
    public Usuario crear(CrearUsuarioComando c) {
        String codigo = validarRolYCodigo(c.rol(), c.codigoEstudiante(), null);
        if (repositorio.existePorUsername(c.username())) {
            throw new ReglaNegocioException("El usuario '" + c.username() + "' ya existe");
        }
        PoliticaPassword.validar(c.password());
        Usuario nuevo = repositorio.guardar(new Usuario(null, c.username(), hasher.hash(c.password()),
                c.rol(), codigo, true));
        auditoria.registrar("USUARIO_CREADO", c.actor(), describir(nuevo));
        return nuevo;
    }

    @Override
    public Optional<Usuario> asegurarAdministrador(String username, String password) {
        if (repositorio.listar().stream().anyMatch(Usuario::esAdministradorActivo)) {
            return Optional.empty();
        }
        if (username == null || username.isBlank()) {
            throw new ReglaNegocioException("Indica el usuario del administrador inicial");
        }
        return Optional.of(crear(new CrearUsuarioComando(username.trim(), password, Rol.ADMINISTRADOR, null,
                ACTOR_ARRANQUE)));
    }

    @Override
    public List<Usuario> listar() {
        return repositorio.listar();
    }

    @Override
    public Usuario buscarPorUsername(String username) {
        return repositorio.buscarPorUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario " + username + " no existe"));
    }

    @Override
    public Usuario actualizar(Long id, ActualizarUsuarioComando c) {
        Usuario usuario = buscar(id);
        String codigo = validarRolYCodigo(c.rol(), c.codigoEstudiante(), id);
        if (usuario.rol() != c.rol()) {
            if (usuario.username().equals(c.actor())) {
                throw new ReglaNegocioException("No puedes cambiar tu propio rol");
            }
            exigirOtroAdministradorActivo(usuario);
        }
        Usuario actualizado = repositorio.guardar(usuario.conRol(c.rol(), codigo));
        auditoria.registrar("USUARIO_ACTUALIZADO", c.actor(), describir(usuario) + " -> " + describir(actualizado));
        return actualizado;
    }

    @Override
    public Usuario cambiarEstado(Long id, boolean activo, String actor) {
        Usuario usuario = buscar(id);
        if (!activo) {
            if (usuario.username().equals(actor)) {
                throw new ReglaNegocioException("No puedes desactivar tu propia cuenta");
            }
            exigirOtroAdministradorActivo(usuario);
        }
        Usuario actualizado = repositorio.guardar(usuario.conActivo(activo));
        auditoria.registrar(activo ? "USUARIO_ACTIVADO" : "USUARIO_DESACTIVADO", actor, "usuario=" + usuario.username());
        return actualizado;
    }

    @Override
    public void eliminar(Long id, String actor) {
        Usuario usuario = buscar(id);
        if (usuario.username().equals(actor)) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta");
        }
        exigirOtroAdministradorActivo(usuario);
        repositorio.eliminar(id);
        auditoria.registrar("USUARIO_ELIMINADO", actor, describir(usuario));
    }

    @Override
    public void restablecerPassword(Long id, String nuevaPassword, String actor) {
        Usuario usuario = buscar(id);
        PoliticaPassword.validar(nuevaPassword);
        repositorio.guardar(usuario.conPasswordHash(hasher.hash(nuevaPassword)));
        auditoria.registrar("PASSWORD_RESTABLECIDA", actor, "usuario=" + usuario.username());
    }

    @Override
    public void cambiarPropia(String username, String passwordActual, String passwordNueva) {
        Usuario usuario = repositorio.buscarPorUsername(username)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario " + username + " no existe"));
        if (!usuario.activo()) {
            throw new AccesoDenegadoException("La cuenta está desactivada");
        }
        // 422 y no 401: el cliente cierra la sesión ante un 401 y aquí solo se equivocó de contraseña
        if (passwordActual == null || !hasher.coincide(passwordActual, usuario.passwordHash())) {
            throw new ReglaNegocioException("La contraseña actual no es correcta");
        }
        PoliticaPassword.validar(passwordNueva);
        if (passwordNueva.equals(passwordActual)) {
            throw new ReglaNegocioException("La contraseña nueva debe ser distinta de la actual");
        }
        repositorio.guardar(usuario.conPasswordHash(hasher.hash(passwordNueva)));
        auditoria.registrar("PASSWORD_CAMBIADA", username, "Cambio de la propia contraseña");
    }

    private Usuario buscar(Long id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario " + id + " no existe"));
    }

    /**
     * Devuelve el código normalizado: para ESTUDIANTE es obligatorio, único y debe estar registrado en el
     * MS Estudiantes; para los demás roles es null.
     */
    private String validarRolYCodigo(Rol rol, String codigoEstudiante, Long idActual) {
        if (rol == null) {
            throw new ReglaNegocioException("Indica el rol");
        }
        if (rol == Rol.SERVICIO) {
            throw new ReglaNegocioException("El rol SERVICIO es interno y no se puede asignar");
        }
        if (rol != Rol.ESTUDIANTE) {
            return null;
        }
        if (codigoEstudiante == null || codigoEstudiante.isBlank()) {
            throw new ReglaNegocioException("Un usuario ESTUDIANTE requiere su código de matrícula");
        }
        String codigo = codigoEstudiante.trim();
        repositorio.buscarPorCodigoEstudiante(codigo)
                .filter(otro -> !otro.id().equals(idActual))
                .ifPresent(otro -> {
                    throw new ReglaNegocioException("El código " + codigo + " ya pertenece al usuario '"
                            + otro.username() + "'");
                });
        if (!estudiantes.existeEstudiante(codigo)) {
            throw new ReglaNegocioException("No hay un estudiante registrado con el código " + codigo
                    + "; regístralo primero en Académico");
        }
        return codigo;
    }

    /** Impide quitar del sistema al último administrador activo (nadie podría gestionarlo después). */
    private void exigirOtroAdministradorActivo(Usuario objetivo) {
        if (!objetivo.esAdministradorActivo()) {
            return;
        }
        long otros = repositorio.listar().stream()
                .filter(Usuario::esAdministradorActivo)
                .filter(u -> !u.id().equals(objetivo.id()))
                .count();
        if (otros == 0) {
            throw new ReglaNegocioException("Debe quedar al menos un administrador activo");
        }
    }

    private static String describir(Usuario u) {
        return "usuario=" + u.username() + " rol=" + u.rol()
                + (u.codigoEstudiante() == null ? "" : " codigo=" + u.codigoEstudiante());
    }
}
