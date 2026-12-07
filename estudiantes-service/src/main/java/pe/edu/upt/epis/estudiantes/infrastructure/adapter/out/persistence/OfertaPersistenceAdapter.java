package pe.edu.upt.epis.estudiantes.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;
import pe.edu.upt.epis.estudiantes.application.port.out.OfertaRepositoryPort;
import pe.edu.upt.epis.estudiantes.domain.model.Curso;
import pe.edu.upt.epis.estudiantes.domain.model.Seccion;

import java.util.List;
import java.util.Optional;

@Component
class OfertaPersistenceAdapter implements OfertaRepositoryPort {

    private final CursoJpaRepository cursos;
    private final SeccionJpaRepository secciones;

    OfertaPersistenceAdapter(CursoJpaRepository cursos, SeccionJpaRepository secciones) {
        this.cursos = cursos;
        this.secciones = secciones;
    }

    @Override
    public Curso guardarCurso(Curso c) {
        CursoEntity entidad = new CursoEntity();
        entidad.id = c.id();
        entidad.codigo = c.codigo();
        entidad.nombre = c.nombre();
        return aDominio(cursos.save(entidad));
    }

    @Override
    public Optional<Curso> buscarCurso(Long id) {
        return cursos.findById(id).map(OfertaPersistenceAdapter::aDominio);
    }

    @Override
    public boolean existeCursoPorCodigo(String codigo) {
        return cursos.existsByCodigo(codigo);
    }

    @Override
    public List<Curso> listarCursos() {
        return cursos.findAll().stream().map(OfertaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public Seccion guardarSeccion(Seccion s) {
        SeccionEntity entidad = new SeccionEntity();
        entidad.id = s.id();
        entidad.cursoId = s.cursoId();
        entidad.codigo = s.codigo();
        entidad.periodo = s.periodo();
        entidad.docente = s.docente();
        return aDominio(secciones.save(entidad));
    }

    @Override
    public Optional<Seccion> buscarSeccion(Long id) {
        return secciones.findById(id).map(OfertaPersistenceAdapter::aDominio);
    }

    @Override
    public List<Seccion> listarSecciones(Long cursoId) {
        List<SeccionEntity> lista = cursoId == null ? secciones.findAll() : secciones.findByCursoId(cursoId);
        return lista.stream().map(OfertaPersistenceAdapter::aDominio).toList();
    }

    @Override
    public long contarCursos() {
        return cursos.count();
    }

    @Override
    public long contarSecciones() {
        return secciones.count();
    }

    private static Curso aDominio(CursoEntity e) {
        return new Curso(e.id, e.codigo, e.nombre);
    }

    private static Seccion aDominio(SeccionEntity e) {
        return new Seccion(e.id, e.cursoId, e.codigo, e.periodo, e.docente);
    }
}
