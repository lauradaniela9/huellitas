package com.huellitas.repositorio;

import com.huellitas.modelo.FotoMascota;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FotoMascotaRepository extends JpaRepository<FotoMascota, Long> {

    // Solo los ids: así la lista no carga los bytes de las imágenes
    @Query("select f.id from FotoMascota f where f.mascota.id = :idMascota order by f.id asc")
    List<Long> idsDeGaleria(@Param("idMascota") Long idMascota);
}
