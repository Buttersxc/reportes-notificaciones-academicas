package pe.edu.upt.epis.ia.application.service;

import pe.edu.upt.epis.ia.application.port.in.ConsultarRecomendacionesUseCase;
import pe.edu.upt.epis.ia.application.port.in.GenerarRecomendacionUseCase;
import pe.edu.upt.epis.ia.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.ia.application.port.out.GeneradorIAPort;
import pe.edu.upt.epis.ia.application.port.out.RecomendacionRepositoryPort;
import pe.edu.upt.epis.ia.domain.model.Recomendacion;
import pe.edu.upt.epis.ia.domain.model.ResumenRecomendaciones;
import pe.edu.upt.epis.ia.domain.model.ReglasRecomendacion;
import pe.edu.upt.epis.ia.domain.model.SolicitudRecomendacion;
import pe.edu.upt.epis.ia.domain.model.TextoIA;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class RecomendacionService implements GenerarRecomendacionUseCase, ConsultarRecomendacionesUseCase {

    private final GeneradorIAPort ia;
    private final String nombreProveedor;
    private final RecomendacionRepositoryPort repositorio;
    private final AuditoriaPort auditoria;

    public RecomendacionService(GeneradorIAPort ia, String nombreProveedor,
                                RecomendacionRepositoryPort repositorio, AuditoriaPort auditoria) {
        this.ia = ia;
        this.nombreProveedor = nombreProveedor;
        this.repositorio = repositorio;
        this.auditoria = auditoria;
    }

    @Override
    public Recomendacion generar(SolicitudRecomendacion s, String usuario) {
        Optional<TextoIA> deIa = ia.generar(s);
        TextoIA texto = deIa.orElseGet(() -> ReglasRecomendacion.aplicar(s));
        String origen = deIa.isPresent() ? nombreProveedor : "REGLAS";
        Recomendacion r = repositorio.guardar(new Recomendacion(null, s.codigoEstudiante(), s.curso(),
                s.evaluacion(), s.nota(), s.promedioCurso(), texto.resumenDesempeno(),
                texto.recomendacionEstudio(), texto.sugerenciaRefuerzo(), origen, LocalDateTime.now()));
        auditoria.registrar("RECOMENDACION_GENERADA", usuario, s.codigoEstudiante() + " " + s.curso() + " (" + origen + ")");
        return r;
    }

    @Override
    public List<Recomendacion> deEstudiante(String codigoEstudiante) {
        return repositorio.porEstudiante(codigoEstudiante);
    }

    @Override
    public ResumenRecomendaciones resumen() {
        Map<String, Long> porOrigen = repositorio.contarPorOrigen();
        return new ResumenRecomendaciones(porOrigen.values().stream().mapToLong(Long::longValue).sum(), porOrigen);
    }
}
