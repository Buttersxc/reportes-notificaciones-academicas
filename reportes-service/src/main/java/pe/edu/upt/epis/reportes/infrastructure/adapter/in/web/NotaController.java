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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.common.security.JwtUsuario;
import pe.edu.upt.epis.reportes.application.port.in.ConsultarNotasUseCase;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase.CorregirNotaComando;
import pe.edu.upt.epis.reportes.application.port.in.PublicarNotaUseCase.PublicarNotaComando;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.ReporteEstudiante;
import pe.edu.upt.epis.reportes.domain.model.ResumenNotas;

import java.util.List;

@RestController
@RequestMapping("/api")
public class NotaController {

    private final PublicarNotaUseCase publicar;
    private final ConsultarNotasUseCase consultar;

    public NotaController(PublicarNotaUseCase publicar, ConsultarNotasUseCase consultar) {
        this.publicar = publicar;
        this.consultar = consultar;
    }

    /** Paso 1 del flujo: el docente publica la nota de un estudiante en una evaluación de su sección. */
    @PostMapping("/notas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public Nota publicar(@Valid @RequestBody PublicarNotaRequest r, @AuthenticationPrincipal JwtUsuario u) {
        return publicar.publicar(new PublicarNotaComando(r.codigoEstudiante().trim(), r.evaluacionId(), r.valor(),
                u.username(), u.esAdministrador()));
    }

    /** Corrección de una nota ya publicada: queda auditada (valor anterior, nuevo y motivo) y se notifica. */
    @PutMapping("/notas/{id}")
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public Nota corregir(@PathVariable Long id, @Valid @RequestBody CorregirNotaRequest r,
                         @AuthenticationPrincipal JwtUsuario u) {
        return publicar.corregir(new CorregirNotaComando(id, r.valor(), r.motivo(), u.username(),
                u.esAdministrador()));
    }

    @GetMapping("/notas/seccion/{seccionId}")
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public List<Nota> notasDeSeccion(@PathVariable Long seccionId, @AuthenticationPrincipal JwtUsuario u) {
        return consultar.notasDeSeccion(seccionId, u.username(), u.esAdministrador());
    }

    /** El estudiante consulta su propio reporte (el código sale del token). */
    @GetMapping("/reportes/mis-notas")
    @PreAuthorize("hasRole('ESTUDIANTE')")
    public ReporteEstudiante misNotas(@AuthenticationPrincipal JwtUsuario u) {
        return consultar.reporteDe(u.codigoEstudiante());
    }

    /** El docente solo ve a los estudiantes de sus secciones y, de ellos, solo esos cursos. */
    @GetMapping("/reportes/estudiantes/{codigo}")
    @PreAuthorize("hasAnyRole('DOCENTE','ADMINISTRADOR')")
    public ReporteEstudiante reporteDe(@PathVariable String codigo, @AuthenticationPrincipal JwtUsuario u) {
        return consultar.reporteDe(codigo.trim(), u.username(), u.esAdministrador());
    }

    /** Totales para el panel del administrador. */
    @GetMapping("/reportes/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResumenNotas resumen() {
        return consultar.resumen();
    }

    public record PublicarNotaRequest(@NotBlank @Size(max = 20) String codigoEstudiante,
                                      @NotNull Long evaluacionId,
                                      @NotNull @DecimalMin("0") @DecimalMax("20") Double valor) {
    }

    public record CorregirNotaRequest(@NotNull @DecimalMin("0") @DecimalMax("20") Double valor,
                                      @NotBlank @Size(max = 200) String motivo) {
    }
}
