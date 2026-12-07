package pe.edu.upt.epis.reportes.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import pe.edu.upt.epis.reportes.application.port.in.GestionarEvaluacionesUseCase;
import pe.edu.upt.epis.reportes.application.port.in.GestionarEvaluacionesUseCase.DatosEvaluacion;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;

import java.time.LocalDate;
import java.util.List;

/** Evaluaciones de cada sección con su peso en el promedio (BD académica: "evaluaciones"). */
@RestController
@RequestMapping("/api/evaluaciones")
public class EvaluacionController {

    private final GestionarEvaluacionesUseCase evaluaciones;

    public EvaluacionController(GestionarEvaluacionesUseCase evaluaciones) {
        this.evaluaciones = evaluaciones;
    }

    /** Cualquier usuario autenticado puede ver las evaluaciones de una sección y sus pesos. */
    @GetMapping
    public List<Evaluacion> listar(@RequestParam Long seccionId) {
        return evaluaciones.listar(seccionId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public Evaluacion crear(@Valid @RequestBody CrearEvaluacionRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return evaluaciones.crear(r.seccionId(), new DatosEvaluacion(r.nombre(), r.peso(), r.fecha()),
                u.username(), u.esAdministrador());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public Evaluacion actualizar(@PathVariable Long id, @Valid @RequestBody EvaluacionRequest r,
                                 @AuthenticationPrincipal JwtUsuario u) {
        return evaluaciones.actualizar(id, new DatosEvaluacion(r.nombre(), r.peso(), r.fecha()),
                u.username(), u.esAdministrador());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal JwtUsuario u) {
        evaluaciones.eliminar(id, u.username(), u.esAdministrador());
    }

    public record CrearEvaluacionRequest(@NotNull Long seccionId,
                                         @NotBlank @Size(max = 100) String nombre,
                                         @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") Double peso,
                                         LocalDate fecha) {
    }

    public record EvaluacionRequest(@NotBlank @Size(max = 100) String nombre,
                                    @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("100") Double peso,
                                    LocalDate fecha) {
    }
}
