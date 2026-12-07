package pe.edu.upt.epis.usuarios;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.common.exception.ServicioNoDisponibleException;
import pe.edu.upt.epis.common.security.Rol;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase.ActualizarUsuarioComando;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase.CrearUsuarioComando;
import pe.edu.upt.epis.usuarios.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.usuarios.application.port.out.PasswordHasherPort;
import pe.edu.upt.epis.usuarios.application.port.out.UsuarioRepositoryPort;
import pe.edu.upt.epis.usuarios.application.service.UsuarioService;
import pe.edu.upt.epis.usuarios.domain.exception.CredencialesInvalidasException;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prueba del núcleo de aplicación con puertos en memoria (sin Spring ni base de datos). */
class UsuarioServiceTest {

    private static final String CLAVE = "secreto123";

    private final List<Usuario> almacen = new ArrayList<>();
    /** Cada entrada: accion|actor|detalle */
    private final List<String> auditoria = new ArrayList<>();
    private long secuencia;
    /** Códigos registrados en el MS Estudiantes (falso) */
    private final Set<String> registrados = Set.of("2021000001", "2021000005", "2021000009");
    private boolean estudiantesCaido;
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        UsuarioRepositoryPort repo = new UsuarioRepositoryPort() {
            public Usuario guardar(Usuario u) {
                Usuario conId = new Usuario(u.id() == null ? ++secuencia : u.id(), u.username(),
                        u.passwordHash(), u.rol(), u.codigoEstudiante(), u.activo());
                almacen.removeIf(x -> x.id().equals(conId.id()));
                almacen.add(conId);
                return conId;
            }

            public Optional<Usuario> buscarPorId(Long id) {
                return almacen.stream().filter(u -> u.id().equals(id)).findFirst();
            }

            public Optional<Usuario> buscarPorUsername(String n) {
                return almacen.stream().filter(u -> u.username().equals(n)).findFirst();
            }

            public Optional<Usuario> buscarPorCodigoEstudiante(String c) {
                return almacen.stream().filter(u -> c.equals(u.codigoEstudiante())).findFirst();
            }

            public boolean existePorUsername(String n) {
                return buscarPorUsername(n).isPresent();
            }

            public List<Usuario> listar() {
                return almacen.stream().sorted(Comparator.comparing(Usuario::id)).toList();
            }

            public void eliminar(Long id) {
                almacen.removeIf(u -> u.id().equals(id));
            }
        };
        PasswordHasherPort hasher = new PasswordHasherPort() {
            public String hash(String p) {
                return "#" + p;
            }

            public boolean coincide(String p, String h) {
                return h.equals("#" + p);
            }
        };
        AuditoriaPort registro = (a, u, d) -> auditoria.add(a + "|" + u + "|" + d);
        servicio = new UsuarioService(repo, hasher, u -> "token-" + u.username(), registro, codigo -> {
            if (estudiantesCaido) {
                throw new ServicioNoDisponibleException("caído");
            }
            return registrados.contains(codigo);
        });
    }

    private Usuario crear(String username, Rol rol, String codigo) {
        return servicio.crear(new CrearUsuarioComando(username, CLAVE, rol, codigo, "admin"));
    }

    private boolean auditado(String accion, String actor) {
        return auditoria.stream().anyMatch(a -> a.startsWith(accion + "|" + actor + "|"));
    }

    @Test
    void loginCorrectoDevuelveTokenYAudita() {
        crear("ana", Rol.DOCENTE, null);
        var r = servicio.login("ana", CLAVE);
        assertEquals("token-ana", r.token());
        assertTrue(auditado("LOGIN", "ana"));
    }

    @Test
    void loginConPasswordIncorrectoFalla() {
        crear("ana", Rol.DOCENTE, null);
        assertThrows(CredencialesInvalidasException.class, () -> servicio.login("ana", "otra"));
    }

    @Test
    void usuarioDesactivadoNoPuedeEntrar() {
        var u = crear("ana", Rol.DOCENTE, null);
        servicio.cambiarEstado(u.id(), false, "admin");
        assertThrows(CredencialesInvalidasException.class, () -> servicio.login("ana", CLAVE));
        assertTrue(auditado("USUARIO_DESACTIVADO", "admin"));
    }

    @Test
    void estudianteRequiereCodigoYServicioNoSePuedeAsignar() {
        assertThrows(ReglaNegocioException.class, () -> crear("e1", Rol.ESTUDIANTE, " "));
        assertThrows(ReglaNegocioException.class, () -> crear("s1", Rol.SERVICIO, null));
    }

    @Test
    void noPermiteUsernameDuplicado() {
        crear("ana", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> crear("ana", Rol.DOCENTE, null));
    }

    @Test
    void laAuditoriaGuardaQuienCreoElUsuario() {
        crear("ana", Rol.ESTUDIANTE, "2021000009");
        assertTrue(auditoria.contains("USUARIO_CREADO|admin|usuario=ana rol=ESTUDIANTE codigo=2021000009"));
    }

    @Test
    void contrasenaCortaOMayorA72BytesSeRechaza() {
        var corta = new CrearUsuarioComando("ana", "1234567", Rol.DOCENTE, null, "admin");
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(corta));
        // 37 caracteres de 2 bytes = 74 bytes
        var larga = new CrearUsuarioComando("ana", "ñ".repeat(37), Rol.DOCENTE, null, "admin");
        assertThrows(ReglaNegocioException.class, () -> servicio.crear(larga));
        assertTrue(almacen.isEmpty());
    }

    @Test
    void actualizarCambiaRolYCodigoYAudita() {
        var u = crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class,
                () -> servicio.actualizar(u.id(), new ActualizarUsuarioComando(Rol.ESTUDIANTE, null, "admin")));

        var estudiante = servicio.actualizar(u.id(), new ActualizarUsuarioComando(Rol.ESTUDIANTE, " 2021000005 ", "admin"));
        assertEquals(Rol.ESTUDIANTE, estudiante.rol());
        assertEquals("2021000005", estudiante.codigoEstudiante());
        assertEquals("luis", estudiante.username());
        assertTrue(auditoria.contains(
                "USUARIO_ACTUALIZADO|admin|usuario=luis rol=DOCENTE -> usuario=luis rol=ESTUDIANTE codigo=2021000005"));

        // al dejar de ser estudiante se borra el código
        assertNull(servicio.actualizar(u.id(), new ActualizarUsuarioComando(Rol.DOCENTE, "2021000005", "admin"))
                .codigoEstudiante());
        assertThrows(RecursoNoEncontradoException.class,
                () -> servicio.actualizar(99L, new ActualizarUsuarioComando(Rol.DOCENTE, null, "admin")));
    }

    @Test
    void elCodigoDeEstudiantePerteneceAUnSoloUsuario() {
        var ana = crear("ana", Rol.ESTUDIANTE, "2021000001");
        var e = assertThrows(ReglaNegocioException.class, () -> crear("otra", Rol.ESTUDIANTE, "2021000001"));
        assertTrue(e.getMessage().contains("'ana'"));

        var luis = crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> servicio.actualizar(luis.id(),
                new ActualizarUsuarioComando(Rol.ESTUDIANTE, "2021000001", "admin")));
        // conservar su propio código al editar no es un duplicado
        servicio.actualizar(ana.id(), new ActualizarUsuarioComando(Rol.ESTUDIANTE, "2021000001", "admin"));
    }

    @Test
    void elCodigoDebeEstarRegistradoEnElMsEstudiantes() {
        var e = assertThrows(ReglaNegocioException.class, () -> crear("ana", Rol.ESTUDIANTE, "2099999999"));
        assertTrue(e.getMessage().contains("regístralo primero"));

        var luis = crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> servicio.actualizar(luis.id(),
                new ActualizarUsuarioComando(Rol.ESTUDIANTE, "2099999999", "admin")));

        // sin el MS Estudiantes no se puede comprobar: no se crea nada (503)
        estudiantesCaido = true;
        assertThrows(ServicioNoDisponibleException.class, () -> crear("ana", Rol.ESTUDIANTE, "2021000001"));
        assertEquals(1, almacen.size());
        // los demás roles no dependen de él
        crear("carla", Rol.DOCENTE, null);
    }

    @Test
    void elAdministradorNoSeDesactivaEliminaNiCambiaSuPropioRol() {
        var admin = crear("admin", Rol.ADMINISTRADOR, null);
        crear("admin2", Rol.ADMINISTRADOR, null);

        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarEstado(admin.id(), false, "admin"));
        assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(admin.id(), "admin"));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.actualizar(admin.id(), new ActualizarUsuarioComando(Rol.DOCENTE, null, "admin")));
        assertTrue(servicio.listar().get(0).esAdministradorActivo());
    }

    @Test
    void siempreQuedaAlMenosUnAdministradorActivo() {
        var admin = crear("admin", Rol.ADMINISTRADOR, null);
        var admin2 = crear("admin2", Rol.ADMINISTRADOR, null);

        servicio.cambiarEstado(admin2.id(), false, "admin");
        // admin2 conserva un token vigente, pero no puede dejar el sistema sin administradores
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarEstado(admin.id(), false, "admin2"));
        assertThrows(ReglaNegocioException.class, () -> servicio.eliminar(admin.id(), "admin2"));
        assertThrows(ReglaNegocioException.class,
                () -> servicio.actualizar(admin.id(), new ActualizarUsuarioComando(Rol.DOCENTE, null, "admin2")));

        // un administrador inactivo sí se puede eliminar
        servicio.eliminar(admin2.id(), "admin");
        assertEquals(1, servicio.listar().size());
    }

    @Test
    void eliminarQuitaElUsuarioYAudita() {
        var u = crear("luis", Rol.DOCENTE, null);
        servicio.eliminar(u.id(), "admin");
        assertTrue(servicio.listar().isEmpty());
        assertTrue(auditoria.contains("USUARIO_ELIMINADO|admin|usuario=luis rol=DOCENTE"));
        assertThrows(RecursoNoEncontradoException.class, () -> servicio.eliminar(u.id(), "admin"));
    }

    @Test
    void elAdministradorInicialSoloSeCreaSiNoHayNingunoActivo() {
        var creado = servicio.asegurarAdministrador(" director ", "ClaveInicial2026");
        assertTrue(creado.isPresent());
        assertEquals("director", creado.get().username());
        assertEquals(Rol.ADMINISTRADOR, creado.get().rol());
        assertEquals("token-director", servicio.login("director", "ClaveInicial2026").token());
        assertTrue(auditado("USUARIO_CREADO", "arranque"));

        // en los arranques siguientes ya hay un administrador activo: no crea otro ni cambia la contraseña
        assertFalse(servicio.asegurarAdministrador("otro", "OtraClave2026").isPresent());
        assertFalse(servicio.asegurarAdministrador("director", "OtraClave2026").isPresent());
        assertEquals(1, servicio.listar().size());
        servicio.login("director", "ClaveInicial2026");
    }

    @Test
    void elAdministradorInicialRespetaLaPoliticaDeContrasena() {
        crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> servicio.asegurarAdministrador("director", "corta"));
        assertThrows(ReglaNegocioException.class, () -> servicio.asegurarAdministrador(" ", "ClaveInicial2026"));
        // el usuario ya existe con otro rol: no se le convierte en administrador
        assertThrows(ReglaNegocioException.class, () -> servicio.asegurarAdministrador("luis", "ClaveInicial2026"));
        assertEquals(1, servicio.listar().size());
    }

    @Test
    void restablecerPasswordPermiteEntrarSoloConLaNueva() {
        var u = crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> servicio.restablecerPassword(u.id(), "corta", "admin"));

        servicio.restablecerPassword(u.id(), "Temporal2026", "admin");
        assertEquals("token-luis", servicio.login("luis", "Temporal2026").token());
        assertThrows(CredencialesInvalidasException.class, () -> servicio.login("luis", CLAVE));
        assertTrue(auditoria.contains("PASSWORD_RESTABLECIDA|admin|usuario=luis"));
    }

    @Test
    void cambiarLaPropiaExigeLaActualYUnaNuevaDistinta() {
        var u = crear("luis", Rol.DOCENTE, null);
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarPropia("luis", "incorrecta", "NuevaClave1"));
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarPropia("luis", CLAVE, CLAVE));
        assertThrows(ReglaNegocioException.class, () -> servicio.cambiarPropia("luis", CLAVE, "corta"));

        servicio.cambiarPropia("luis", CLAVE, "NuevaClave1");
        servicio.login("luis", "NuevaClave1");
        assertTrue(auditado("PASSWORD_CAMBIADA", "luis"));

        servicio.cambiarEstado(u.id(), false, "admin");
        assertThrows(AccesoDenegadoException.class, () -> servicio.cambiarPropia("luis", "NuevaClave1", "OtraClave2"));
    }
}
