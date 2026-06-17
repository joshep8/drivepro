package com.drivepro.app.repository;

import com.drivepro.app.entity.Observacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ObservacionRepository extends JpaRepository<Observacion, UUID> {

    List<Observacion> findByAlumnoIdUsuarioOrderByFechaCreacionDesc(UUID idAlumno);

    List<Observacion> findByProfesorIdUsuarioOrderByFechaCreacionDesc(UUID idProfesor);
}
