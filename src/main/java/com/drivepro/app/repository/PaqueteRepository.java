package com.drivepro.app.repository;

import com.drivepro.app.entity.Paquete;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaqueteRepository extends JpaRepository<Paquete, Integer> {

    List<Paquete> findByEstadoTrue();

    List<Paquete> findByTipoLicenciaIdTipoLicenciaAndEstadoTrue(Integer idTipoLicencia);
}
