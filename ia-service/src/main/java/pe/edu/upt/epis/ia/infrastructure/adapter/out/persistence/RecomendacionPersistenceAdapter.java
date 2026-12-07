package pe.edu.upt.epis.ia.infrastructure.adapter.out.persistence;

import java.util.Map;
import java.util.LinkedHashMap;
import org.springframework.stereotype.Component;
import pe.edu.upt.epis.ia.application.port.out.RecomendacionRepositoryPort;
import pe.edu.upt.epis.ia.domain.model.Recomendacion;

import java.util.List;

@Component
class RecomendacionPersistenceAdapter implements RecomendacionRepositoryPort {

    private final RecomendacionJpaRepository jpa;

    RecomendacionPersistenceAdapter(RecomendacionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Recomendacion guardar(Recomendacion r) {
        RecomendacionEntity e = new RecomendacionEntity();
        e.id = r.id();
        e.codigoEstudiante = r.codigoEstudiante();
        e.curso = r.curso();
        e.evaluacion = r.evaluacion();
        e.nota = r.nota();
        e.promedioCurso = r.promedioCurso();
        e.resumenDesempeno = recortar(r.resumenDesempeno());
        e.recomendacionEstudio = recortar(r.recomendacionEstudio());
        e.sugerenciaRefuerzo = recortar(r.sugerenciaRefuerzo());
        e.generadaPor = r.generadaPor();
        e.fecha = r.fecha();
        return aDominio(jpa.save(e));
    }

    @Override
    public List<Recomendacion> porEstudiante(String codigoEstudiante) {
        return jpa.findByCodigoEstudianteOrderByFechaDescIdDesc(codigoEstudiante).stream()
                .map(RecomendacionPersistenceAdapter::aDominio).toList();
    }

    @Override
    public Map<String, Long> contarPorOrigen() {
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (Object[] fila : jpa.contarPorOrigen()) {
            conteo.put((String) fila[0], (Long) fila[1]);
        }
        return conteo;
    }

    private static String recortar(String texto) {
        return texto.length() <= 1000 ? texto : texto.substring(0, 1000);
    }

    private static Recomendacion aDominio(RecomendacionEntity e) {
        return new Recomendacion(e.id, e.codigoEstudiante, e.curso, e.evaluacion, e.nota, e.promedioCurso,
                e.resumenDesempeno, e.recomendacionEstudio, e.sugerenciaRefuerzo, e.generadaPor, e.fecha);
    }
}
