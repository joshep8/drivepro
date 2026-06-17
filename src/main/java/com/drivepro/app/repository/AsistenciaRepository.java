package com.drivepro.app.repository;

import com.drivepro.app.entity.Asistencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AsistenciaRepository extends JpaRepository<Asistencia, UUID> {

    Optional<Asistencia> findByCitaIdCita(UUID idCita);

    boolean existsByCitaIdCita(UUID idCita);

    @org.springframework.data.jpa.repository.Query("SELECT a.cita.idCita FROM Asistencia a WHERE a.cita.alumno.idUsuario = :idAlumno AND a.presente = false")
    java.util.Set<UUID> findIdCitasFaltadasByAlumno(@org.springframework.data.repository.query.Param("idAlumno") UUID idAlumno);
}
