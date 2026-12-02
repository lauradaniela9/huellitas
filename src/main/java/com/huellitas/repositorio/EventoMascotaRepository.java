package com.huellitas.repositorio;

import com.huellitas.modelo.EventoMascota;
import com.huellitas.modelo.TipoEvento;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventoMascotaRepository extends JpaRepository<EventoMascota, Long> {

    // HU-11 / RF-14: historial de una mascota, del más antiguo al más reciente
    List<EventoMascota> findByMascotaIdOrderByIdAsc(Long idMascota);

    // registros de un autor (paneles del Veterinario y del Voluntario)
    List<EventoMascota> findTop8ByAutorIdAndTipoInOrderByIdDesc(Long idAutor, Collection<TipoEvento> tipos);

    List<EventoMascota> findByAutorIdAndTipoInOrderByIdDesc(Long idAutor, Collection<TipoEvento> tipos);

    long countByAutorIdAndTipo(Long idAutor, TipoEvento tipo);

    boolean existsByMascotaIdAndTipo(Long idMascota, TipoEvento tipo);

    boolean existsByAutorId(Long idAutor);

    // CR-001: ¿el veterinario ya registró la revisión médica final?
    boolean existsByMascotaIdAndTipoAndDetalleStartingWith(Long idMascota, TipoEvento tipo, String comienzo);

    // Actividad de los últimos días (página Historial)
    List<EventoMascota> findByFechaAfterOrderByIdDesc(LocalDateTime desde);

    // Cuántas mascotas distintas atendió un veterinario
    @Query("select count(distinct e.mascota.id) from EventoMascota e where e.autor.id = :idAutor and e.tipo in :tipos")
    long contarMascotasAtendidas(@Param("idAutor") Long idAutor, @Param("tipos") Collection<TipoEvento> tipos);
}
