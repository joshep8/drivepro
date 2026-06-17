package com.drivepro.app.entity;

import com.drivepro.app.enums.ProgresoEstado;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "progreso_paquete")
@Getter @Setter @NoArgsConstructor
public class ProgresoPaquete {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_progreso")
    private UUID idProgreso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_paquete", nullable = false)
    private Paquete paquete;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_compra")
    private Compra compra;

    @Column(name = "horas_totales", nullable = false)
    private Integer horasTotales;

    @Column(name = "horas_consumidas", nullable = false)
    private Integer horasConsumidas = 0;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_progreso", nullable = false, columnDefinition = "progreso_estado")
    private ProgresoEstado estadoProgreso = ProgresoEstado.activo;

    @Column(name = "ultima_actualizacion")
    private OffsetDateTime ultimaActualizacion;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = OffsetDateTime.now(); ultimaActualizacion = OffsetDateTime.now(); }

    @PreUpdate
    protected void onUpdate() { ultimaActualizacion = OffsetDateTime.now(); }

    public int getHorasRestantes() { return horasTotales - horasConsumidas; }

    public int getPorcentajeAvance() {
        if (horasTotales == 0) return 0;
        return (int) Math.round((horasConsumidas * 100.0) / horasTotales);
    }
}
