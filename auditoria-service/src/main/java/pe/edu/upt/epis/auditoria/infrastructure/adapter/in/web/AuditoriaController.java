package pe.edu.upt.epis.auditoria.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.auditoria.application.port.in.ConsultarAuditoriaUseCase;
import pe.edu.upt.epis.auditoria.application.port.in.RegistrarAuditoriaUseCase;
import pe.edu.upt.epis.auditoria.domain.model.RegistroAuditoria;
import pe.edu.upt.epis.auditoria.domain.model.ResumenAuditoria;

import java.util.List;

@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final RegistrarAuditoriaUseCase registrar;
    private final ConsultarAuditoriaUseCase consultar;

    public AuditoriaController(RegistrarAuditoriaUseCase registrar, ConsultarAuditoriaUseCase consultar) {
        this.registrar = registrar;
        this.consultar = consultar;
    }

    /** Lo invocan los demás microservicios con su token de servicio. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SERVICIO','ADMINISTRADOR')")
    public RegistroAuditoria registrar(@Valid @RequestBody RegistroRequest r) {
        return registrar.registrar(r.servicio(), r.accion(), r.usuario(), r.detalle());
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RegistroAuditoria> consultar(@RequestParam(required = false) String servicio,
                                             @RequestParam(required = false) String usuario,
                                             @RequestParam(required = false) String accion,
                                             @RequestParam(defaultValue = "100") int limite) {
        return consultar.consultar(servicio, usuario, accion, limite);
    }

    /** Totales para el panel del administrador. */
    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResumenAuditoria resumen() {
        return consultar.resumen();
    }

    public record RegistroRequest(@NotBlank @Size(max = 50) String servicio,
                                  @NotBlank @Size(max = 60) String accion,
                                  @NotBlank @Size(max = 50) String usuario,
                                  String detalle) {
    }
}
