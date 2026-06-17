package com.drivepro.app.repository;

import com.drivepro.app.entity.Cita;
import com.drivepro.app.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CitaRepository extends JpaRepository<Cita, UUID> {

    /**
     * JOIN FETCH carga tipoLicencia, alumno y profesor en una sola query.
     * Evita LazyInitializationException en Thymeleaf.
     */
    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        LEFT JOIN FETCH c.progreso
        WHERE c.alumno.idUsuario = :idAlumno
        ORDER BY c.fechaHoraInicio DESC
        """)
    List<Cita> findByAlumnoIdUsuarioOrderByFechaHoraInicioDesc(
            @Param("idAlumno") UUID idAlumno);

    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        WHERE c.profesor.idUsuario = :idProfesor
        ORDER BY c.fechaHoraInicio DESC
        """)
    List<Cita> findByProfesorIdUsuarioOrderByFechaHoraInicioDesc(
            @Param("idProfesor") UUID idProfesor);

    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        WHERE c.estadoCita = :estado
        """)
    List<Cita> findByEstadoCita(@Param("estado") BookingStatus estado);

    /** Para el dashboard admin — carga todas las relaciones */
    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        ORDER BY c.fechaHoraInicio DESC
        """)
    List<Cita> findAllWithRelations();

    /** Slots ocupados del instructor (para el wizard) */
    @Query("""
        SELECT c FROM Cita c
        WHERE c.profesor.idUsuario = :idProfesor
          AND c.estadoCita NOT IN ('cancelada', 'expirada')
          AND c.fechaHoraInicio < :hasta
          AND c.fechaHoraFin   > :desde
        """)
    List<Cita> findSlotsOcupadosProfesor(
            @Param("idProfesor") UUID idProfesor,
            @Param("desde")      OffsetDateTime desde,
            @Param("hasta")      OffsetDateTime hasta);

    /** Citas de un día con relaciones cargadas */
    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        WHERE c.fechaHoraInicio >= :inicioDia
          AND c.fechaHoraInicio <  :finDia
        ORDER BY c.fechaHoraInicio ASC
        """)
    List<Cita> findCitasDelDia(
            @Param("inicioDia") OffsetDateTime inicioDia,
            @Param("finDia")    OffsetDateTime finDia);

    /**
     * Carga una cita con TODAS sus relaciones para la página de confirmación.
     * Evita LazyInitializationException al acceder a cita.compra.paquete.tipoLicencia
     */
    @Query("""
        SELECT c FROM Cita c
        JOIN FETCH c.tipoLicencia
        JOIN FETCH c.alumno
        JOIN FETCH c.profesor
        LEFT JOIN FETCH c.vehiculo
        LEFT JOIN FETCH c.compra comp
        LEFT JOIN FETCH comp.paquete pkg
        LEFT JOIN FETCH pkg.tipoLicencia
        LEFT JOIN FETCH c.progreso
        WHERE c.idCita = :id
        """)
    Optional<Cita> findByIdWithRelations(@Param("id") UUID id);
}