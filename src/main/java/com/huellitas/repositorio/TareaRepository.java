package com.huellitas.repositorio;

import com.huellitas.modelo.EstadoTarea;
import com.huellitas.modelo.Tarea;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TareaRepository extends JpaRepository<Tarea, Long> {

    List<Tarea> findAllByOrderByIdDesc();

    List<Tarea> findByEstadoOrderByIdDesc(EstadoTarea estado);

    List<Tarea> findByVoluntarioIdOrderByIdDesc(Long idVoluntario);

    long countByEstado(EstadoTarea estado);

    long countByVoluntarioIdAndEstado(Long idVoluntario, EstadoTarea estado);

    boolean existsByVoluntarioId(Long idVoluntario);

    boolean existsByCreadaPorId(Long idUsuario);
}
