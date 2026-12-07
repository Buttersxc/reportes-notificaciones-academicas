package pe.edu.upt.epis.estudiantes.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.estudiantes.application.port.in.GestionarOfertaUseCase;
import pe.edu.upt.epis.estudiantes.application.port.in.MatricularUseCase;
import pe.edu.upt.epis.estudiantes.domain.model.Curso;
import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;
import pe.edu.upt.epis.estudiantes.domain.model.Seccion;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OfertaController {

    private final GestionarOfertaUseCase oferta;
    private final MatricularUseCase matriculas;

    public OfertaController(GestionarOfertaUseCase oferta, MatricularUseCase matriculas) {
        this.oferta = oferta;
        this.matriculas = matriculas;
    }

    @PostMapping("/cursos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Curso crearCurso(@Valid @RequestBody CursoRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return oferta.crearCurso(r.codigo(), r.nombre(), u.username());
    }

    @GetMapping("/cursos")
    public List<Curso> cursos() {
        return oferta.listarCursos();
    }

    @PostMapping("/secciones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Seccion crearSeccion(@Valid @RequestBody SeccionRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return oferta.crearSeccion(r.cursoId(), r.codigo(), r.periodo(), r.docente(), u.username());
    }

    @PutMapping("/secciones/{id}/docente")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Seccion asignarDocente(@PathVariable Long id, @Valid @RequestBody DocenteRequest r,
                                  @AuthenticationPrincipal JwtUsuario u) {
        return oferta.asignarDocente(id, r.docente(), u.username());
    }

    @GetMapping("/secciones")
    public List<Seccion> secciones(@RequestParam(required = false) Long cursoId) {
        return oferta.listarSecciones(cursoId);
    }

    @GetMapping("/secciones/{id}")
    public Seccion seccion(@PathVariable Long id) {
        return oferta.buscarSeccion(id);
    }

    /** Alumnos matriculados en la sección: el docente solo ve los de sus secciones. */
    @GetMapping("/secciones/{id}/estudiantes")
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public List<MatriculaDetalle> alumnos(@PathVariable Long id, @AuthenticationPrincipal JwtUsuario u) {
        return matriculas.alumnosDe(id, u.username(), u.esAdministrador());
    }

    public record CursoRequest(@NotBlank @Size(max = 20) String codigo, @NotBlank @Size(max = 150) String nombre) {
    }

    public record SeccionRequest(@NotNull Long cursoId, @NotBlank @Size(max = 10) String codigo,
                                 @NotBlank @Size(max = 10) String periodo, @NotBlank @Size(max = 50) String docente) {
    }

    public record DocenteRequest(@NotBlank @Size(max = 50) String docente) {
    }
}
