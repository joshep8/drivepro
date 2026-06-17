package com.drivepro.app.entity;

import com.drivepro.app.enums.EstadoUsuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "usuarios")
@Getter @Setter @NoArgsConstructor
public class Usuario {

    @Id
    @Column(name = "id_usuario")
    private UUID idUsuario;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(name = "correo", nullable = false, unique = true)
    private String correo;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "numero_documento", length = 20)
    private String numeroDocumento;

    @Column(name = "numero_telefono", length = 20)
    private String numeroTelefono;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_rol", nullable = false)
    private Rol rol;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    /**
     * @JdbcTypeCode(SqlTypes.NAMED_ENUM) le dice a Hibernate que envíe
     * el valor como tipo ENUM nativo de PostgreSQL (no como VARCHAR).
     * Esto resuelve: "column estado_usuario is of type estado_usuario
     * but expression is of type character varying"
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_usuario", nullable = false, columnDefinition = "estado_usuario")
    private EstadoUsuario estadoUsuario = EstadoUsuario.activo;

    @Column(name = "licencias_texto", length = 50)
    private String licenciasTexto;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
        updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public String getNombreCompleto() {
        return nombre + " " + apellido;
    }

    public String[] getLicenciasArray() {
        if (licenciasTexto == null || licenciasTexto.isBlank()) return new String[0];
        return licenciasTexto.split(",");
    }
}
