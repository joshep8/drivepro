package com.drivepro.app.entity;

import com.drivepro.app.enums.NotifEstado;
import com.drivepro.app.enums.NotifTipo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "notificaciones")
@Getter @Setter @NoArgsConstructor
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_notificacion")
    private UUID idNotificacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "mensaje", nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo_notificacion", nullable = false, columnDefinition = "notif_tipo")
    private NotifTipo tipoNotificacion = NotifTipo.info;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_notificacion", nullable = false, columnDefinition = "notif_estado")
    private NotifEstado estadoNotificacion = NotifEstado.no_leida;

    @Column(name = "fecha_envio")
    private OffsetDateTime fechaEnvio;

    @Column(name = "fecha_lectura")
    private OffsetDateTime fechaLectura;

    @PrePersist
    protected void onCreate() { fechaEnvio = OffsetDateTime.now(); }

    public void marcarLeida() {
        this.estadoNotificacion = NotifEstado.leida;
        this.fechaLectura = OffsetDateTime.now();
    }
}
