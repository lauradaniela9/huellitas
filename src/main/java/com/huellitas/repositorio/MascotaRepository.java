package com.huellitas.repositorio;

import com.huellitas.modelo.EstadoMascota;
import com.huellitas.modelo.Mascota;
import com.huellitas.modelo.TipoEvento;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MascotaRepository extends JpaRepository<Mascota, Long> {

    // HU-06 / RF-08: buscar por nombre (si el nombre viene vacío trae todas)
    List<Mascota> findByNombreContainingIgnoreCaseOrderByIdDesc(String nombre);

    // HU-06 / RF-08: buscar por nombre y por estado
    List<Mascota> findByNombreContainingIgnoreCaseAndEstadoOrderByIdDesc(String nombre, EstadoMascota estado);

    // consultas para listas y paneles
    List<Mascota> findByEstadoOrderByIdDesc(EstadoMascota estado);

    List<Mascota> findByRegistradaPorIdOrderByIdDesc(Long idUsuario);

    long countByEstado(EstadoMascota estado);

    long countByEspecie(String especie);

    long countByRegistradaPorId(Long idUsuario);

    long countByRegistradaPorIdAndEstado(Long idUsuario, EstadoMascota estado);

    boolean existsByRegistradaPorId(Long idUsuario);

    // Mascotas en los estados indicados que NO tienen ningún registro de los tipos indicados (por ejemplo, ninguna evaluación ni vacuna)
    @Query("select m from Mascota m where m.estado in :estados and not exists "
            + "(select e.id from EventoMascota e where e.mascota = m and e.tipo in :tipos) order by m.id asc")
    List<Mascota> findSinEventos(@Param("estados") Collection<EstadoMascota> estados, @Param("tipos") Collection<TipoEvento> tipos);

    // Ingresos recientes (página Historial)
    List<Mascota> findByFechaIngresoGreaterThanEqualOrderByIdDesc(LocalDate desde);
}
