-- =============================================================
--  V1__baseline_schema.sql
--  Baseline de la base de datos existente en Supabase.
--  Flyway registra este script como punto de partida pero
--  NO lo ejecuta (baseline-on-migrate=true).
--  Sirve como documentación del estado actual del schema.
-- =============================================================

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
    numero_documento VARCHAR(20)  NOT NULL DEFAULT '',
    numero_telefono  VARCHAR(20),
    bio              TEXT,
    id_rol           INTEGER      NOT NULL DEFAULT 3 REFERENCES roles(id_rol),
    activo           BOOLEAN      NOT NULL DEFAULT TRUE,
    estado_usuario   estado_usuario NOT NULL DEFAULT 'activo',
    licencias        license_type[],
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
    (3, 'alumno');

INSERT INTO tipo_licencia (id_tipo_licencia, categoria, codigo, descripcion) VALUES
    (1, 'Automático', 'A-I',   'Ideal para quienes comienzan. Vehículo con transmisión automática, más fácil de manejar.'),
    (2, 'Mecánico', 'A-IIa', 'Para conductores que quieren dominar la transmisión manual y ampliar su licencia.');

