package pe.edu.upt.epis.estudiantes.application.port.in;

import pe.edu.upt.epis.estudiantes.domain.model.Estudiante;
import pe.edu.upt.epis.estudiantes.domain.model.MatriculaDetalle;

import java.util.List;

public interface GestionarEstudiantesUseCase {

    Estudiante registrar(String codigo, String nombres, String apellidos, String usuario);

    List<Estudiante> listar();

    Estudiante buscarPorCodigo(String codigo);

    List<MatriculaDetalle> matriculasDe(String codigoEstudiante);
}
