package pe.edu.upt.epis.usuarios.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.usuarios.application.port.in.AutenticarUseCase;
import pe.edu.upt.epis.usuarios.application.port.in.CambiarPasswordUseCase;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticarUseCase autenticar;
    private final CambiarPasswordUseCase cambiarPassword;

    public AuthController(AutenticarUseCase autenticar, CambiarPasswordUseCase cambiarPassword) {
        this.autenticar = autenticar;
        this.cambiarPassword = cambiarPassword;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        var r = autenticar.login(request.username(), request.password());
        return new LoginResponse(r.token(), r.usuario().username(), r.usuario().rol().name(),
                r.usuario().codigoEstudiante());
    }

    /** Cualquier rol cambia su propia contraseña; el usuario sale del token, no del cuerpo. */
    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ESTUDIANTE','DOCENTE','ADMINISTRADOR')")
    public void cambiarPassword(@Valid @RequestBody CambiarPasswordRequest r, @AuthenticationPrincipal JwtUsuario u) {
        cambiarPassword.cambiarPropia(u.username(), r.actual(), r.nueva());
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {
    }

    public record LoginResponse(String token, String username, String rol, String codigoEstudiante) {
    }

    public record CambiarPasswordRequest(@NotBlank String actual, @NotBlank String nueva) {
    }
}
