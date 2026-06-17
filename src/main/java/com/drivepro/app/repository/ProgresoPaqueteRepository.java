package com.drivepro.app.repository;

import com.drivepro.app.entity.ProgresoPaquete;
import com.drivepro.app.enums.ProgresoEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProgresoPaqueteRepository extends JpaRepository<ProgresoPaquete, UUID> {

    @Query("""
        SELECT p FROM ProgresoPaquete p
        JOIN FETCH p.paquete pk
        JOIN FETCH pk.tipoLicencia
        WHERE p.usuario.idUsuario = :idUsuario
        """)
    List<ProgresoPaquete> findByUsuarioIdUsuario(@Param("idUsuario") UUID idUsuario);

    @Query("""
        SELECT p FROM ProgresoPaquete p
        JOIN FETCH p.paquete pk
        JOIN FETCH pk.tipoLicencia
        WHERE p.usuario.idUsuario = :idUsuario
          AND p.estadoProgreso = :estado
        """)
    List<ProgresoPaquete> findByUsuarioIdUsuarioAndEstadoProgreso(
            @Param("idUsuario") UUID idUsuario,
            @Param("estado")    ProgresoEstado estado);

    @Query("""
        SELECT p FROM ProgresoPaquete p
        JOIN FETCH p.paquete pk
        JOIN FETCH pk.tipoLicencia
        LEFT JOIN FETCH p.compra c
        WHERE p.idProgreso = :idProgreso
        """)
    Optional<ProgresoPaquete> findByIdWithRelations(@Param("idProgreso") UUID idProgreso);

    Optional<ProgresoPaquete> findByCompraIdCompra(UUID idCompra);
}
