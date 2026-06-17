package com.drivepro.app.repository;

import com.drivepro.app.entity.TipoLicencia;
import com.drivepro.app.enums.LicenseType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TipoLicenciaRepository extends JpaRepository<TipoLicencia, Integer> {
    Optional<TipoLicencia> findByCodigo(LicenseType codigo);
}
