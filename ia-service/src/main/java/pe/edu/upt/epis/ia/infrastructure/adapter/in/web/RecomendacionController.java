package pe.edu.upt.epis.ia.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.ia.application.port.in.ConsultarRecomendacionesUseCase;
import pe.edu.upt.epis.ia.application.port.in.GenerarRecomendacionUseCase;
import pe.edu.upt.epis.ia.domain.model.Recomendacion;
import pe.edu.upt.epis.ia.domain.model.ResumenRecomendaciones;
import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;

import java.util.List;

@RestController
@RequestMapping("/api/ia")
public class RecomendacionController {

    private final GenerarRecomendacionUseCase generar;
    private final ConsultarRecomendacionesUseCase consultar;

    public RecomendacionController(GenerarRecomendacionUseCase generar, ConsultarRecomendacionesUseCase consultar) {
        this.generar = generar;
        this.consultar = consultar;
    }

    @PostMapping("/recomendacion")
    @PreAuthorize("hasAnyRole('SERVICIO','DOCENTE','ADMINISTRADOR')")
    public Recomendacion generar(@Valid @RequestBody SolicitudRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return generar.generar(new SolicitudRecomendacion(r.codigoEstudiante(), r.curso(), r.evaluacion(),
                r.nota(), r.promedioCurso(), r.evaluacionesRegistradas()), u.username());
    }

    /** Recomendaciones de todos los cursos del estudiante: solo para él o el administrador. */
    @GetMapping("/recomendaciones/{codigo}")
    @PreAuthorize("hasRole('ADMINISTRADOR') or #codigo == authentication.principal.codigoEstudiante()")
    public List<Recomendacion> deEstudiante(@PathVariable String codigo) {
        return consultar.deEstudiante(codigo);
    }

    /** Totales para el panel del administrador. */
    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResumenRecomendaciones resumen() {
        return consultar.resumen();
    }

    public record SolicitudRequest(@NotBlank @Size(max = 20) String codigoEstudiante,
                                   @NotBlank @Size(max = 150) String curso,
                                   @NotBlank @Size(max = 100) String evaluacion,
                                   @NotNull Double nota, @NotNull Double promedioCurso,
                                   int evaluacionesRegistradas) {
    }
}
