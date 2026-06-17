package com.drivepro.app.repository;

import com.drivepro.app.entity.Recibo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ReciboRepository extends JpaRepository<Recibo, UUID> {

    Optional<Recibo> findByCompraIdCompra(UUID idCompra);

    Optional<Recibo> findByCodigoRecibo(String codigoRecibo);
}
