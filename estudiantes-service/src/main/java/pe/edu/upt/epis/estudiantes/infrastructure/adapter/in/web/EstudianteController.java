package pe.edu.upt.epis.estudiantes.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.estudiantes.application.port.in.GestionarEstudiantesUseCase;
import pe.edu.upt.epis.estudiantes.domain.model.Estudiante;
import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;

import java.util.List;

@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteController {

    /** El docente no consulta estudiantes sueltos: ve a los suyos en GET /api/secciones/{id}/estudiantes. */
    private static final String PROPIO_O_PERSONAL = "hasAnyRole('ADMINISTRADOR','SERVICIO') "
            + "or #codigo == authentication.principal.codigoEstudiante()";

    private final GestionarEstudiantesUseCase estudiantes;

    public EstudianteController(GestionarEstudiantesUseCase estudiantes) {
        this.estudiantes = estudiantes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Estudiante registrar(@Valid @RequestBody EstudianteRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return estudiantes.registrar(r.codigo(), r.nombres(), r.apellidos(), u.username());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<Estudiante> listar() {
        return estudiantes.listar();
    }

    @GetMapping("/{codigo}")
    @PreAuthorize(PROPIO_O_PERSONAL)
    public Estudiante porCodigo(@PathVariable String codigo) {
        return estudiantes.buscarPorCodigo(codigo);
    }

    @GetMapping("/{codigo}/matriculas")
    @PreAuthorize(PROPIO_O_PERSONAL)
    public List<MatriculaDetalle> matriculas(@PathVariable String codigo) {
        return estudiantes.matriculasDe(codigo);
    }

    public record EstudianteRequest(@NotBlank @Size(max = 20) String codigo,
                                    @NotBlank @Size(max = 100) String nombres,
                                    @NotBlank @Size(max = 100) String apellidos) {
    }
}
