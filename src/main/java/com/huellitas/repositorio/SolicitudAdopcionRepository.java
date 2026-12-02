package com.huellitas.repositorio;

import com.huellitas.modelo.EstadoSolicitud;
import com.huellitas.modelo.SolicitudAdopcion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudAdopcionRepository extends JpaRepository<SolicitudAdopcion, Long> {

    List<SolicitudAdopcion> findAllByOrderByIdDesc();

    List<SolicitudAdopcion> findByEstadoOrderByIdAsc(EstadoSolicitud estado);

    List<SolicitudAdopcion> findByEstadoOrderByIdDesc(EstadoSolicitud estado);

    List<SolicitudAdopcion> findByAdoptanteIdOrderByIdDesc(Long idAdoptante);

    List<SolicitudAdopcion> findByMascotaIdAndEstado(Long idMascota, EstadoSolicitud estado);

    long countByEstado(EstadoSolicitud estado);

    long countByAdoptanteIdAndEstado(Long idAdoptante, EstadoSolicitud estado);

    boolean existsByAdoptanteIdAndMascotaIdAndEstado(Long idAdoptante, Long idMascota, EstadoSolicitud estado);

    boolean existsByAdoptanteId(Long idAdoptante);

    boolean existsByResueltaPorId(Long idUsuario);
}
