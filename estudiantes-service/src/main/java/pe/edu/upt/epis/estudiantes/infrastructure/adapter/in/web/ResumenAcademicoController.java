package pe.edu.upt.epis.estudiantes.infrastructure.adapter.in.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.upt.epis.estudiantes.application.port.in.ConsultarResumenAcademicoUseCase;
import pe.edu.upt.epis.estudiantes.domain.model.ResumenAcademico;

/** Totales para el panel del administrador. */
@RestController
@RequestMapping("/api/academico")
public class ResumenAcademicoController {

    private final ConsultarResumenAcademicoUseCase resumen;

    public ResumenAcademicoController(ConsultarResumenAcademicoUseCase resumen) {
        this.resumen = resumen;
    }

    @GetMapping("/resumen")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResumenAcademico resumen() {
        return resumen.resumen();
    }
}
