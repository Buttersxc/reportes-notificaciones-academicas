package pe.edu.upt.epis.estudiantes.application.service;

import pe.edu.upt.epis.common.exception.AccesoDenegadoException;
import pe.edu.upt.epis.common.exception.RecursoNoEncontradoException;
import pe.edu.upt.epis.common.exception.ReglaNegocioException;
import pe.edu.upt.epis.estudiantes.application.port.in.GestionarEstudiantesUseCase;
import pe.edu.upt.epis.estudiantes.application.port.in.GestionarOfertaUseCase;
import pe.edu.upt.epis.estudiantes.application.port.in.ConsultarResumenAcademicoUseCase;
import pe.edu.upt.epis.estudiantes.application.port.in.MatricularUseCase;
import pe.edu.upt.epis.estudiantes.application.port.out.AuditoriaPort;
import pe.edu.upt.epis.estudiantes.application.port.out.EstudianteRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.MatriculaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.OfertaRepositoryPort;
import pe.edu.upt.epis.estudiantes.application.port.out.UsuariosPort;
import pe.edu.upt.epis.estudiantes.domain.model.CuentaUsuario;
import pe.edu.upt.epis.estudiantes.domain.model.Curso;
import pe.edu.upt.epis.estudiantes.domain.model.Estudiante;
import pe.edu.upt.epis.estudiantes.domain.model.Matricula;
import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;
import pe.edu.upt.epis.estudiantes.domain.model.ResumenAcademico;
import pe.edu.upt.epis.estudiantes.domain.model.Seccion;

import java.util.Comparator;
import java.util.List;

/** Casos de uso de estudiantes, oferta académica y matrícula (sin dependencias de framework). */
public class AcademicoService implements GestionarEstudiantesUseCase, GestionarOfertaUseCase, MatricularUseCase,
        ConsultarResumenAcademicoUseCase {

    private final EstudianteRepositoryPort estudiantes;
    private final OfertaRepositoryPort oferta;
    private final MatriculaRepositoryPort matriculas;
    private final AuditoriaPort auditoria;
    private final UsuariosPort usuarios;

    public AcademicoService(EstudianteRepositoryPort estudiantes, OfertaRepositoryPort oferta,
                            MatriculaRepositoryPort matriculas, AuditoriaPort auditoria, UsuariosPort usuarios) {
        this.estudiantes = estudiantes;
        this.oferta = oferta;
        this.matriculas = matriculas;
        this.auditoria = auditoria;
        this.usuarios = usuarios;
    }

    // ---- Estudiantes ----

    @Override
    public Estudiante registrar(String codigo, String nombres, String apellidos, String usuario) {
        if (estudiantes.buscarPorCodigo(codigo).isPresent()) {
            throw new ReglaNegocioException("Ya existe un estudiante con código " + codigo);
        }
        Estudiante nuevo = estudiantes.guardar(new Estudiante(null, codigo, nombres, apellidos));
        auditoria.registrar("ESTUDIANTE_REGISTRADO", usuario, "codigo=" + codigo);
        return nuevo;
    }

    @Override
    public List<Estudiante> listar() {
        return estudiantes.listar();
    }

    @Override
    public Estudiante buscarPorCodigo(String codigo) {
        return estudiantes.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el estudiante " + codigo));
    }

    @Override
    public List<MatriculaDetalle> matriculasDe(String codigoEstudiante) {
        Estudiante e = buscarPorCodigo(codigoEstudiante);
        return matriculas.porEstudiante(e.id()).stream().map(m -> detalle(e, m)).toList();
    }

    // ---- Oferta académica ----

    @Override
    public Curso crearCurso(String codigo, String nombre, String usuario) {
        if (oferta.existeCursoPorCodigo(codigo)) {
            throw new ReglaNegocioException("Ya existe el curso " + codigo);
        }
        Curso curso = oferta.guardarCurso(new Curso(null, codigo, nombre));
        auditoria.registrar("CURSO_CREADO", usuario, "codigo=" + codigo);
        return curso;
    }

    @Override
    public List<Curso> listarCursos() {
        return oferta.listarCursos();
    }

    @Override
    public Seccion crearSeccion(Long cursoId, String codigo, String periodo, String docente, String usuario) {
        oferta.buscarCurso(cursoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + cursoId));
        String elegido = validarDocente(docente);
        Seccion seccion = oferta.guardarSeccion(new Seccion(null, cursoId, codigo, periodo, elegido));
        auditoria.registrar("SECCION_CREADA", usuario, "curso=" + cursoId + " seccion=" + codigo + " " + periodo
                + " docente=" + elegido);
        return seccion;
    }

    @Override
    public Seccion asignarDocente(Long seccionId, String docente, String usuario) {
        Seccion actual = buscarSeccion(seccionId);
        String elegido = validarDocente(docente);
        Seccion actualizada = oferta.guardarSeccion(actual.conDocente(elegido));
        auditoria.registrar("SECCION_DOCENTE_ASIGNADO", usuario, "seccion=" + seccionId + ": "
                + actual.docente() + " -> " + elegido);
        return actualizada;
    }

    /** El docente debe existir en el MS Usuarios, tener el rol DOCENTE y estar activo. Devuelve el username limpio. */
    private String validarDocente(String docente) {
        if (docente == null || docente.isBlank()) {
            throw new ReglaNegocioException("Indica el docente de la sección");
        }
        String username = docente.trim();
        CuentaUsuario cuenta = usuarios.buscar(username)
                .orElseThrow(() -> new ReglaNegocioException("No existe el usuario '" + username + "'"));
        if (!CuentaUsuario.DOCENTE.equals(cuenta.rol())) {
            throw new ReglaNegocioException("El usuario '" + username + "' no es docente (rol " + cuenta.rol() + ")");
        }
        if (!cuenta.activo()) {
            throw new ReglaNegocioException("El docente '" + username + "' está desactivado");
        }
        return username;
    }

    @Override
    public List<Seccion> listarSecciones(Long cursoId) {
        return oferta.listarSecciones(cursoId);
    }

    @Override
    public Seccion buscarSeccion(Long id) {
        return oferta.buscarSeccion(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la sección " + id));
    }

    // ---- Matrícula ----

    @Override
    public MatriculaDetalle matricular(String codigoEstudiante, Long seccionId, String usuario) {
        Estudiante e = buscarPorCodigo(codigoEstudiante);
        oferta.buscarSeccion(seccionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la sección " + seccionId));
        if (matriculas.existe(e.id(), seccionId)) {
            throw new ReglaNegocioException("El estudiante ya está matriculado en la sección " + seccionId);
        }
        Matricula m = matriculas.guardar(new Matricula(null, e.id(), seccionId));
        auditoria.registrar("MATRICULA_REGISTRADA", usuario, "estudiante=" + codigoEstudiante + " seccion=" + seccionId);
        return detalle(e, m);
    }

    @Override
    public List<MatriculaDetalle> alumnosDe(Long seccionId, String usuario, boolean administrador) {
        Seccion seccion = buscarSeccion(seccionId);
        if (!administrador && !usuario.equals(seccion.docente())) {
            throw new AccesoDenegadoException("Solo el docente de la sección o el administrador pueden ver sus alumnos");
        }
        return matriculas.porSeccion(seccionId).stream()
                .map(m -> detalle(estudiantes.buscarPorId(m.estudianteId()).orElseThrow(
                        () -> new RecursoNoEncontradoException("No existe el estudiante " + m.estudianteId())), m))
                .sorted(Comparator.comparing(MatriculaDetalle::nombreEstudiante))
                .toList();
    }

    @Override
    public ResumenAcademico resumen() {
        return new ResumenAcademico(estudiantes.contar(), oferta.contarCursos(), oferta.contarSecciones(),
                matriculas.contar());
    }

    private MatriculaDetalle detalle(Estudiante e, Matricula m) {
        Seccion s = oferta.buscarSeccion(m.seccionId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la sección " + m.seccionId()));
        Curso c = oferta.buscarCurso(s.cursoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + s.cursoId()));
        return new MatriculaDetalle(m.id(), e.codigo(), e.nombreCompleto(), s.id(),
                c.codigo(), c.nombre(), s.codigo(), s.periodo(), s.docente());
    }
}
