package com.drivepro.app.entity;

import com.drivepro.app.enums.LicenseType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tipo_licencia")
@Getter @Setter @NoArgsConstructor
public class TipoLicencia {

    @Id
    @Column(name = "id_tipo_licencia")
    private Integer idTipoLicencia;

    @Column(name = "categoria", nullable = false, length = 100)
    private String categoria;

    /**
     * LicenseTypeConverter (autoApply=true) se aplica automáticamente.
     * Traduce A_I <-> "A-I" al leer/escribir en PostgreSQL.
     */
    @Column(name = "codigo", nullable = false, columnDefinition = "license_type")
    private LicenseType codigo;

    @Column(name = "descripcion", columnDefinition = "TEXT")
    private String descripcion;
}
