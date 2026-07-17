-- =============================================================
--  V1__baseline_schema.sql
--  Esquema inicial y semillas de DrivePro en una sola migración.
-- =============================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ------------------------------------------------------------
-- ENUMs
-- ------------------------------------------------------------
CREATE TYPE booking_status   AS ENUM ('pendiente','confirmada','cancelada','expirada','completada');
CREATE TYPE payment_status   AS ENUM ('pendiente','pagado','expirado','fallido');
CREATE TYPE progreso_estado  AS ENUM ('activo','consumido','cancelado');
CREATE TYPE estado_usuario   AS ENUM ('activo','inactivo','apto','no_apto');
CREATE TYPE vehiculo_estado  AS ENUM ('activo','mantenimiento','baja');
CREATE TYPE license_type     AS ENUM ('A-I','A-IIa');
CREATE TYPE package_tier     AS ENUM ('bronce','plata','oro','suelto');
CREATE TYPE documento_estado AS ENUM ('pendiente','aprobado','rechazado');
CREATE TYPE documento_tipo   AS ENUM ('dni','medico','otro');
CREATE TYPE notif_estado     AS ENUM ('no_leida','leida');
CREATE TYPE notif_tipo       AS ENUM ('info','reserva','pago','recordatorio');
CREATE TYPE asistencia_estado AS ENUM ('asistio','falto');

-- ------------------------------------------------------------
-- Catálogos sin dependencias externas
-- ------------------------------------------------------------
CREATE TABLE roles (
    id_rol     INTEGER PRIMARY KEY,
    nombre_rol VARCHAR(50) NOT NULL
);

CREATE TABLE tipo_licencia (
    id_tipo_licencia INTEGER PRIMARY KEY,
    categoria        VARCHAR(100) NOT NULL,
    codigo           license_type NOT NULL,
    descripcion      TEXT
);

-- ------------------------------------------------------------
-- usuarios (depende de roles)
-- ------------------------------------------------------------
CREATE TABLE usuarios (
    id_usuario       UUID PRIMARY KEY,
    nombre           VARCHAR(100) NOT NULL,
    apellido         VARCHAR(100) NOT NULL,
    correo           VARCHAR(255) NOT NULL UNIQUE,
    password_hash    VARCHAR(255),
    numero_documento VARCHAR(20)  NOT NULL DEFAULT '',
    numero_telefono  VARCHAR(20),
    bio              TEXT,
    id_rol           INTEGER      NOT NULL DEFAULT 3 REFERENCES roles(id_rol),
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    estado_usuario   estado_usuario NOT NULL DEFAULT 'activo',
    licencias        license_type[],
    licencias_texto  VARCHAR(50),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- paquetes (depende de tipo_licencia)
-- ------------------------------------------------------------
CREATE TABLE paquetes (
    id_paquete       SERIAL PRIMARY KEY,
    id_tipo_licencia INTEGER     NOT NULL REFERENCES tipo_licencia(id_tipo_licencia),
    tier             package_tier NOT NULL,
    descripcion      TEXT        NOT NULL,
    cantidad_horas   INTEGER     NOT NULL,
    precio           NUMERIC(10,2) NOT NULL,
    estado           BOOLEAN     NOT NULL DEFAULT TRUE
);

-- ------------------------------------------------------------
-- vehiculos (depende de usuarios y tipo_licencia)
-- ------------------------------------------------------------
CREATE TABLE vehiculos (
    id_vehiculo      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    marca            VARCHAR(100) NOT NULL,
    modelo           VARCHAR(100) NOT NULL,
    placa            VARCHAR(20)  NOT NULL UNIQUE,
    color            VARCHAR(50),
    anio_fabricacion INTEGER,
    estado           vehiculo_estado NOT NULL DEFAULT 'activo',
    id_tipo_licencia INTEGER     NOT NULL REFERENCES tipo_licencia(id_tipo_licencia),
    id_profesor      UUID REFERENCES usuarios(id_usuario),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- compras (depende de usuarios y paquetes)
-- ------------------------------------------------------------
CREATE TABLE compras (
    id_compra    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario   UUID        NOT NULL REFERENCES usuarios(id_usuario),
    id_paquete   INTEGER     NOT NULL REFERENCES paquetes(id_paquete),
    monto_total  NUMERIC(10,2) NOT NULL,
    metodo       VARCHAR(50) NOT NULL DEFAULT 'efectivo',
    estado_pago  payment_status NOT NULL DEFAULT 'pendiente',
    codigo_pago  VARCHAR(100),
    fecha_compra TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    paid_at      TIMESTAMPTZ,
    expires_at   TIMESTAMPTZ NOT NULL DEFAULT NOW() + INTERVAL '3 days',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- progreso_paquete (depende de usuarios, paquetes, compras)
-- ------------------------------------------------------------
CREATE TABLE progreso_paquete (
    id_progreso         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario          UUID    NOT NULL REFERENCES usuarios(id_usuario),
    id_paquete          INTEGER NOT NULL REFERENCES paquetes(id_paquete),
    id_compra           UUID REFERENCES compras(id_compra),
    horas_totales       INTEGER NOT NULL,
    horas_consumidas    INTEGER NOT NULL DEFAULT 0,
    estado_progreso     progreso_estado NOT NULL DEFAULT 'activo',
    ultima_actualizacion TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- citas (depende de usuarios, tipo_licencia, vehiculos,
--        compras, progreso_paquete)
-- ------------------------------------------------------------
CREATE TABLE citas (
    id_cita          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_alumno        UUID        NOT NULL REFERENCES usuarios(id_usuario),
    id_profesor      UUID        NOT NULL REFERENCES usuarios(id_usuario),
    id_tipo_licencia INTEGER     NOT NULL REFERENCES tipo_licencia(id_tipo_licencia),
    id_vehiculo      UUID REFERENCES vehiculos(id_vehiculo),
    id_compra        UUID REFERENCES compras(id_compra),
    id_progreso      UUID REFERENCES progreso_paquete(id_progreso),
    fecha_hora_inicio TIMESTAMPTZ NOT NULL,
    fecha_hora_fin    TIMESTAMPTZ NOT NULL,
    estado_cita      booking_status NOT NULL DEFAULT 'pendiente',
    precio           NUMERIC(10,2) NOT NULL DEFAULT 0,
    detalle          TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- asistencias (depende de citas y usuarios)
-- ------------------------------------------------------------
CREATE TABLE asistencias (
    id_asistencia   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_cita         UUID    NOT NULL UNIQUE REFERENCES citas(id_cita),
    presente        BOOLEAN NOT NULL,
    observaciones   TEXT,
    registrado_por  UUID    NOT NULL REFERENCES usuarios(id_usuario),
    fecha_registro  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- documentos_alumno (depende de usuarios)
-- ------------------------------------------------------------
CREATE TABLE documentos_alumno (
    id_documento      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario        UUID           NOT NULL REFERENCES usuarios(id_usuario),
    tipo_documento    documento_tipo NOT NULL,
    ruta_documento    TEXT,
    estado_validacion documento_estado NOT NULL DEFAULT 'pendiente',
    notas             TEXT,
    validado_por      UUID REFERENCES usuarios(id_usuario),
    validado_at       TIMESTAMPTZ,
    fecha_carga       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- notificaciones (depende de usuarios)
-- ------------------------------------------------------------
CREATE TABLE notificaciones (
    id_notificacion     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario          UUID       NOT NULL REFERENCES usuarios(id_usuario),
    titulo              VARCHAR(200) NOT NULL,
    mensaje             TEXT        NOT NULL,
    tipo_notificacion   notif_tipo  NOT NULL DEFAULT 'info',
    estado_notificacion notif_estado NOT NULL DEFAULT 'no_leida',
    fecha_envio         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    fecha_lectura       TIMESTAMPTZ
);

-- ------------------------------------------------------------
-- observaciones (depende de usuarios y citas)
-- ------------------------------------------------------------
CREATE TABLE observaciones (
    id_observacion UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_usuario     UUID NOT NULL REFERENCES usuarios(id_usuario),
    id_profesor    UUID NOT NULL REFERENCES usuarios(id_usuario),
    id_cita        UUID REFERENCES citas(id_cita),
    descripcion    TEXT NOT NULL,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- recibos (depende de compras)
-- ------------------------------------------------------------
CREATE TABLE recibos (
    id_recibo        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    id_compra        UUID        NOT NULL UNIQUE REFERENCES compras(id_compra),
    codigo_recibo    VARCHAR(100) NOT NULL,
    fecha_generacion TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- Datos iniciales
-- ------------------------------------------------------------
INSERT INTO roles (id_rol, nombre_rol) VALUES
    (1, 'administrador'),
    (2, 'instructor'),
    (3, 'alumno')
ON CONFLICT (id_rol) DO NOTHING;

INSERT INTO tipo_licencia (id_tipo_licencia, categoria, codigo, descripcion) VALUES
    (1, 'Automático', 'A-I', 'Ideal para quienes comienzan. Vehículo con transmisión automática, más fácil de manejar.'),
    (2, 'Mecánico', 'A-IIa', 'Para conductores que quieren dominar la transmisión manual y ampliar su licencia.')
ON CONFLICT (id_tipo_licencia) DO NOTHING;

INSERT INTO paquetes (id_paquete, id_tipo_licencia, tier, descripcion, cantidad_horas, precio, estado) VALUES
    (1, 1, 'suelto', 'Clase suelta A-I', 1, 80.00, true),
    (2, 1, 'bronce', 'Paquete Bronce A-I', 6, 480.00, true),
    (3, 1, 'plata', 'Paquete Plata A-I', 8, 608.00, true),
    (4, 1, 'oro', 'Paquete Oro A-I', 10, 720.00, true),
    (5, 2, 'suelto', 'Clase suelta A-IIa', 1, 100.00, true),
    (6, 2, 'bronce', 'Paquete Bronce A-IIa', 6, 600.00, true),
    (7, 2, 'plata', 'Paquete Plata A-IIa', 8, 760.00, true),
    (8, 2, 'oro', 'Paquete Oro A-IIa', 10, 900.00, true)
ON CONFLICT (id_paquete) DO UPDATE SET
    descripcion    = EXCLUDED.descripcion,
    cantidad_horas = EXCLUDED.cantidad_horas,
    precio         = EXCLUDED.precio,
    estado         = EXCLUDED.estado;

INSERT INTO usuarios (
    id_usuario, nombre, apellido, correo, password_hash, numero_documento,
    id_rol, activo, estado_usuario, licencias_texto, created_at, updated_at
) VALUES
    (
        '11111111-1111-1111-1111-111111111111',
        'Administrador', 'DrivePro', 'admin00@gmail.com',
        crypt('admin123', gen_salt('bf')),
        '00000000', 1, true, 'activo', NULL, NOW(), NOW()
    ),
    (
        '22222222-2222-2222-2222-222222222222',
        'Carlos', 'Mendoza', 'carlos@drivepro.com',
        crypt('instructor123', gen_salt('bf')),
        '10000001', 2, true, 'activo', 'A-I', NOW(), NOW()
    ),
    (
        '33333333-3333-3333-3333-333333333333',
        'Luis', 'Ramírez', 'luis@drivepro.com',
        crypt('instructor123', gen_salt('bf')),
        '10000002', 2, true, 'activo', 'A-IIa', NOW(), NOW()
    )
ON CONFLICT (correo) DO UPDATE SET
    password_hash   = EXCLUDED.password_hash,
    id_rol          = EXCLUDED.id_rol,
    activo          = EXCLUDED.activo,
    estado_usuario  = EXCLUDED.estado_usuario,
    licencias_texto = EXCLUDED.licencias_texto;

INSERT INTO vehiculos (
    id_vehiculo, marca, modelo, placa, color, anio_fabricacion, estado,
    id_tipo_licencia, id_profesor, created_at, updated_at
) VALUES
    (
        '44444444-4444-4444-4444-444444444444', 'Toyota', 'Yaris', 'ABC-123', 'Blanco', 2021,
        'activo', 1, '22222222-2222-2222-2222-222222222222', NOW(), NOW()
    ),
    (
        '55555555-5555-5555-5555-555555555555', 'Honda', 'Civic', 'XYZ-789', 'Negro', 2020,
        'activo', 2, '33333333-3333-3333-3333-333333333333', NOW(), NOW()
    )
ON CONFLICT (placa) DO NOTHING;
