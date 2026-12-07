package pe.edu.upt.epis.usuarios.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.common.security.Rol;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase.ActualizarUsuarioComando;
import pe.edu.upt.epis.usuarios.application.port.in.GestionarUsuariosUseCase.CrearUsuarioComando;
import pe.edu.upt.epis.usuarios.domain.model.Usuario;

import java.util.List;

/** Gestión de usuarios: solo el Administrador. Las reglas de contraseña las aplica el núcleo (PoliticaPassword). */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class UsuarioController {

    private final GestionarUsuariosUseCase usuarios;

    public UsuarioController(GestionarUsuariosUseCase usuarios) {
        this.usuarios = usuarios;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody CrearUsuarioRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return UsuarioResponse.de(usuarios.crear(
                new CrearUsuarioComando(r.username().trim(), r.password(), r.rol(), r.codigoEstudiante(), u.username())));
    }

    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarios.listar().stream().map(UsuarioResponse::de).toList();
    }

    /** Consulta interna del MS Estudiantes (token de servicio) al asignar el docente de una sección. */
    @GetMapping("/username/{username}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SERVICIO')")
    public UsuarioResponse porUsername(@PathVariable String username) {
        return UsuarioResponse.de(usuarios.buscarPorUsername(username));
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id, @Valid @RequestBody ActualizarUsuarioRequest r,
                                      @AuthenticationPrincipal JwtUsuario u) {
        return UsuarioResponse.de(usuarios.actualizar(id,
                new ActualizarUsuarioComando(r.rol(), r.codigoEstudiante(), u.username())));
    }

    @PatchMapping("/{id}/estado")
    public UsuarioResponse cambiarEstado(@PathVariable Long id, @RequestParam boolean activo,
                                         @AuthenticationPrincipal JwtUsuario u) {
        return UsuarioResponse.de(usuarios.cambiarEstado(id, activo, u.username()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal JwtUsuario u) {
        usuarios.eliminar(id, u.username());
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecerPassword(@PathVariable Long id, @Valid @RequestBody RestablecerPasswordRequest r,
                                    @AuthenticationPrincipal JwtUsuario u) {
        usuarios.restablecerPassword(id, r.password(), u.username());
    }

    public record CrearUsuarioRequest(
            @NotBlank @Size(min = 3, max = 50) String username,
            @NotBlank String password,
            @NotNull Rol rol,
            @Size(max = 20) String codigoEstudiante) {
    }

    public record ActualizarUsuarioRequest(@NotNull Rol rol, @Size(max = 20) String codigoEstudiante) {
    }

    public record RestablecerPasswordRequest(@NotBlank String password) {
    }

    public record UsuarioResponse(Long id, String username, Rol rol, String codigoEstudiante, boolean activo) {
        static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.id(), u.username(), u.rol(), u.codigoEstudiante(), u.activo());
        }
    }
}
