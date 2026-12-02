package com.huellitas.repositorio;

import com.huellitas.modelo.Rol;
import com.huellitas.modelo.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByCorreo(String correo);          // RF-01

    boolean existsByCorreo(String correo);                   // RN-01 (correo único)

    List<Usuario> findAllByOrderByIdAsc();                   // RF-04 (lista de usuarios)

    // Sprint 2
    boolean existsByCorreoAndIdNot(String correo, Long id);  // correo único al editar

    List<Usuario> findByRolAndActivoTrueOrderByNombreAsc(Rol rol);

    long countByRol(Rol rol);

    long countByRolAndActivoTrue(Rol rol);

    long countByActivo(boolean activo);
}
