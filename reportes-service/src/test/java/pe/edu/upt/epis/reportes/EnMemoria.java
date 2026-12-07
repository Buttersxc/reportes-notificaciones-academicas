package pe.edu.upt.epis.reportes;

import pe.edu.upt.epis.reportes.application.port.out.EstudiantesPort;
import pe.edu.upt.epis.reportes.application.port.out.EvaluacionRepositoryPort;
import pe.edu.upt.epis.reportes.application.port.out.NotaRepositoryPort;
import pe.edu.upt.epis.reportes.domain.model.Evaluacion;
import pe.edu.upt.epis.reportes.domain.model.MatriculaInfo;
import pe.edu.upt.epis.reportes.domain.model.Nota;
import pe.edu.upt.epis.reportes.domain.model.SeccionInfo;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Puertos de salida en memoria para probar el núcleo de aplicación sin Spring ni base de datos.
 * Sección 10 (INF-101 A, docente "docente") con los estudiantes 2021000001 y 2021000002 matriculados;
 * sección 20 a cargo de "otro".
 */
class EnMemoria {

    final Map<Long, Nota> notas = new LinkedHashMap<>();
    final Map<Long, Evaluacion> evaluaciones = new LinkedHashMap<>();
    private long secuenciaNotas;
    private long secuenciaEvaluaciones;

    final NotaRepositoryPort notaRepo = new NotaRepositoryPort() {
        public Nota guardar(Nota n) {
            Long id = n.id() == null ? ++secuenciaNotas : n.id();
            Nota conId = new Nota(id, n.codigoEstudiante(), n.nombreEstudiante(), n.matriculaId(), n.seccionId(),
                    n.codigoCurso(), n.nombreCurso(), n.codigoSeccion(), n.periodo(), n.evaluacionId(),
                    n.evaluacion(), n.valor(), n.fecha(), n.publicadoPor(), n.fechaCorreccion(), n.corregidoPor());
            notas.put(id, conId);
            return conId;
        }

        public Optional<Nota> buscar(Long id) {
            return Optional.ofNullable(notas.get(id));
        }

        public List<Nota> porEstudiante(String codigo) {
            return notas.values().stream().filter(n -> n.codigoEstudiante().equals(codigo)).toList();
        }

        public List<Nota> porSeccion(Long seccionId) {
            return notas.values().stream().filter(n -> n.seccionId().equals(seccionId)).toList();
        }

        public boolean existe(String codigo, Long evaluacionId) {
            return notas.values().stream().anyMatch(n -> n.codigoEstudiante().equals(codigo)
                    && Objects.equals(n.evaluacionId(), evaluacionId));
        }

        public long contarPorEvaluacion(Long evaluacionId) {
            return notas.values().stream().filter(n -> Objects.equals(n.evaluacionId(), evaluacionId)).count();
        }

        public long contar() {
            return notas.size();
        }

        public long contarCorregidas() {
            return notas.values().stream().filter(Nota::corregida).count();
        }

        public long contarDesde(double minimo) {
            return notas.values().stream().filter(n -> n.valor() >= minimo).count();
        }

        public long contarEstudiantes() {
            return notas.values().stream().map(Nota::codigoEstudiante).distinct().count();
        }

        public List<Nota> sinEvaluacion() {
            return notas.values().stream().filter(n -> n.evaluacionId() == null)
                    .sorted(Comparator.comparing(Nota::fecha).thenComparing(Nota::id).reversed()).toList();
        }
    };

    final EvaluacionRepositoryPort evaluacionRepo = new EvaluacionRepositoryPort() {
        public Evaluacion guardar(Evaluacion e) {
            Long id = e.id() == null ? ++secuenciaEvaluaciones : e.id();
            Evaluacion conId = new Evaluacion(id, e.seccionId(), e.nombre(), e.peso(), e.fecha(), e.creadaPor());
            evaluaciones.put(id, conId);
            return conId;
        }

        public Optional<Evaluacion> buscar(Long id) {
            return Optional.ofNullable(evaluaciones.get(id));
        }

        public List<Evaluacion> porSeccion(Long seccionId) {
            return new ArrayList<>(evaluaciones.values().stream().filter(e -> e.seccionId().equals(seccionId)).toList());
        }

        public void eliminar(Long id) {
            evaluaciones.remove(id);
        }

        public long contar() {
            return evaluaciones.size();
        }
    };

    final EstudiantesPort estudiantes = new EstudiantesPort() {
        public Optional<MatriculaInfo> buscarMatricula(String codigo, Long seccionId) {
            if (seccionId != 10L || !(codigo.equals("2021000001") || codigo.equals("2021000002"))) {
                return Optional.empty();
            }
            String nombre = codigo.equals("2021000001") ? "Ana Torres" : "Luis Mamani";
            return Optional.of(new MatriculaInfo(codigo.endsWith("1") ? 1L : 2L, codigo, nombre, 10L,
                    "INF-101", "Ingeniería de Software", "A", "2026-II", "docente"));
        }

        public List<MatriculaInfo> matriculasDe(String codigo) {
            return buscarMatricula(codigo, 10L).stream().toList();
        }

        public Optional<SeccionInfo> buscarSeccion(Long seccionId) {
            if (seccionId == 10L) {
                return Optional.of(new SeccionInfo(10L, 1L, "A", "2026-II", "docente"));
            }
            if (seccionId == 20L) {
                return Optional.of(new SeccionInfo(20L, 2L, "B", "2026-II", "otro"));
            }
            return Optional.empty();
        }
    };

    Evaluacion evaluacion(Long seccionId, String nombre, double peso) {
        return evaluacionRepo.guardar(new Evaluacion(null, seccionId, nombre, peso, null, "docente"));
    }

    /** Nota antigua (anterior a las evaluaciones): solo trae el nombre de la evaluación como texto. */
    Nota notaAntigua(String codigo, Long seccionId, String evaluacion, double valor, LocalDateTime fecha) {
        return notaRepo.guardar(new Nota(null, codigo, "Estudiante " + codigo, 1L, seccionId, "INF-101",
                "Ingeniería de Software", "A", "2026-II", null, evaluacion, valor, fecha, "docente", null, null));
    }
}
