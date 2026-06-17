package com.drivepro.app.repository;

import com.drivepro.app.entity.Usuario;
import com.drivepro.app.enums.EstadoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    /** Todos los instructores activos (id_rol = 2) */
    @Query("SELECT u FROM Usuario u WHERE u.rol.idRol = 2 AND u.activo = true")
    List<Usuario> findAllInstructoresActivos();

    /** Todos los alumnos activos (id_rol = 3) */
    @Query("SELECT u FROM Usuario u WHERE u.rol.idRol = 3 AND u.activo = true")
    List<Usuario> findAllAlumnosActivos();

    List<Usuario> findByRolIdRolAndActivo(Integer idRol, Boolean activo);

    List<Usuario> findByEstadoUsuario(EstadoUsuario estadoUsuario);
}
