package com.drivepro.app.repository;

import com.drivepro.app.entity.DocumentoAlumno;
import com.drivepro.app.enums.DocumentoEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentoAlumnoRepository extends JpaRepository<DocumentoAlumno, UUID> {

    List<DocumentoAlumno> findByUsuarioIdUsuario(UUID idUsuario);

    @Query("""
        SELECT d FROM DocumentoAlumno d
        JOIN FETCH d.usuario
        WHERE d.estadoValidacion = :estado
        """)
    List<DocumentoAlumno> findByEstadoValidacionWithUsuario(@Param("estado") DocumentoEstado estado);
}
