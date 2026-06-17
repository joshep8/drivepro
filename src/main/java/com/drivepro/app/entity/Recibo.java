package com.drivepro.app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "recibos")
@Getter @Setter @NoArgsConstructor
public class Recibo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_recibo")
    private UUID idRecibo;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_compra", nullable = false, unique = true)
    private Compra compra;

    @Column(name = "codigo_recibo", nullable = false, length = 100)
    private String codigoRecibo;

    @Column(name = "fecha_generacion")
    private OffsetDateTime fechaGeneracion;

    @PrePersist
    protected void onCreate() {
        fechaGeneracion = OffsetDateTime.now();
    }
}
