package com.drivepro.app.repository;

import com.drivepro.app.entity.Compra;
import com.drivepro.app.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CompraRepository extends JpaRepository<Compra, UUID> {

    /**
     * Carga compras con usuario + paquete + tipoLicencia en una sola query.
     * Evita LazyInitializationException al acceder a c.paquete.tipoLicencia.codigo
     * en Thymeleaf — que causaba ERR_INCOMPLETE_CHUNKED_ENCODING.
     */
    @Query("""
        SELECT c FROM Compra c
        JOIN FETCH c.usuario
        JOIN FETCH c.paquete p
        JOIN FETCH p.tipoLicencia
        ORDER BY c.createdAt DESC
        """)
    List<Compra> findAllWithRelations();

    @Query("""
        SELECT c FROM Compra c
        JOIN FETCH c.usuario
        JOIN FETCH c.paquete p
        JOIN FETCH p.tipoLicencia
        WHERE c.usuario.idUsuario = :idUsuario
        ORDER BY c.createdAt DESC
        """)
    List<Compra> findByUsuarioIdUsuarioOrderByCreatedAtDesc(
            @Param("idUsuario") UUID idUsuario);

    List<Compra> findByEstadoPago(PaymentStatus estadoPago);

    List<Compra> findByUsuarioIdUsuarioAndEstadoPago(UUID idUsuario, PaymentStatus estadoPago);
}
