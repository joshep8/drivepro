package com.drivepro.app.repository;

import com.drivepro.app.entity.Vehiculo;
import com.drivepro.app.enums.VehiculoEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VehiculoRepository extends JpaRepository<Vehiculo, UUID> {

    @Query("""
        SELECT v FROM Vehiculo v
        JOIN FETCH v.tipoLicencia
        LEFT JOIN FETCH v.profesor
        """)
    List<Vehiculo> findAllWithRelations();

    @Query("""
        SELECT v FROM Vehiculo v
        JOIN FETCH v.tipoLicencia
        LEFT JOIN FETCH v.profesor
        WHERE v.estado = :estado
        """)
    List<Vehiculo> findByEstado(@Param("estado") VehiculoEstado estado);

    /**
     * Vehículos activos de un instructor específico.
     * No filtra por tipo de licencia — el instructor ya está validado
     * para la licencia elegida. Así se evita el error de ID hardcodeado.
     */
    @Query("""
        SELECT v FROM Vehiculo v
        JOIN FETCH v.tipoLicencia
        JOIN FETCH v.profesor
        WHERE v.profesor.idUsuario = :idProfesor
          AND v.estado = 'activo'
        """)
    List<Vehiculo> findActivosByProfesor(@Param("idProfesor") UUID idProfesor);

    @Query("""
        SELECT v FROM Vehiculo v
        JOIN FETCH v.tipoLicencia
        LEFT JOIN FETCH v.profesor
        WHERE v.profesor.idUsuario = :idProfesor
        """)
    List<Vehiculo> findByProfesorIdUsuario(@Param("idProfesor") UUID idProfesor);

    @Query("""
        SELECT v FROM Vehiculo v
        JOIN FETCH v.tipoLicencia
        LEFT JOIN FETCH v.profesor
        WHERE v.tipoLicencia.idTipoLicencia = :idTipoLicencia
          AND v.estado = :estado
        """)
    List<Vehiculo> findByTipoLicenciaIdTipoLicenciaAndEstado(
            @Param("idTipoLicencia") Integer idTipoLicencia,
            @Param("estado") VehiculoEstado estado);
}
