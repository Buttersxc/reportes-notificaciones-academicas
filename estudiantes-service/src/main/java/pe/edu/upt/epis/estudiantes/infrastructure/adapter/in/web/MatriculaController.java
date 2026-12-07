package pe.edu.upt.epis.estudiantes.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.estudiantes.application.port.in.MatricularUseCase;
import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;

@RestController
@RequestMapping("/api/matriculas")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class MatriculaController {

    private final MatricularUseCase matricular;

    public MatriculaController(MatricularUseCase matricular) {
        this.matricular = matricular;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MatriculaDetalle matricular(@Valid @RequestBody MatriculaRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return matricular.matricular(r.codigoEstudiante(), r.seccionId(), u.username());
    }

    public record MatriculaRequest(@NotBlank String codigoEstudiante, @NotNull Long seccionId) {
    }
}
