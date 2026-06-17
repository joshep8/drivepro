package com.drivepro.app.entity;

import com.drivepro.app.enums.DocumentoEstado;
import com.drivepro.app.enums.DocumentoTipo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "documentos_alumno")
@Getter @Setter @NoArgsConstructor
public class DocumentoAlumno {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_documento")
    private UUID idDocumento;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo_documento", nullable = false, columnDefinition = "documento_tipo")
    private DocumentoTipo tipoDocumento;

    @Column(name = "ruta_documento", columnDefinition = "TEXT")
    private String rutaDocumento;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_validacion", nullable = false, columnDefinition = "documento_estado")
    private DocumentoEstado estadoValidacion = DocumentoEstado.pendiente;

    @Column(name = "notas", columnDefinition = "TEXT")
    private String notas;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validado_por")
    private Usuario validadoPor;

    @Column(name = "validado_at")
    private OffsetDateTime validadoAt;

    @Column(name = "fecha_carga")
    private OffsetDateTime fechaCarga;

    @PrePersist
    protected void onCreate() { fechaCarga = OffsetDateTime.now(); }
}
