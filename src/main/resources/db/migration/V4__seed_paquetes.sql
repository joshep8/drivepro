-- =============================================================
--  V4__seed_paquetes.sql
--  Inserta los paquetes reales de DrivePro.
--  Se ejecuta automáticamente con Flyway al arrancar.
-- =============================================================

INSERT INTO paquetes (id_paquete, descripcion, cantidad_horas, precio, estado, tier, id_tipo_licencia) VALUES
(1, 'Clase suelta A-I',    1,  80.00, true, 'suelto', 1),
(2, 'Paquete Bronce A-I',  6, 480.00, true, 'bronce', 1),
(3, 'Paquete Plata A-I',   8, 608.00, true, 'plata',  1),
(4, 'Paquete Oro A-I',    10, 720.00, true, 'oro',    1),
(5, 'Clase suelta A-IIa',  1, 100.00, true, 'suelto', 2),
(6, 'Paquete Bronce A-IIa',6, 600.00, true, 'bronce', 2),
(7, 'Paquete Plata A-IIa', 8, 760.00, true, 'plata',  2),
(8, 'Paquete Oro A-IIa',  10, 900.00, true, 'oro',    2)
ON CONFLICT (id_paquete) DO UPDATE SET
    descripcion    = EXCLUDED.descripcion,
    cantidad_horas = EXCLUDED.cantidad_horas,
    precio         = EXCLUDED.precio,
    estado         = EXCLUDED.estado;
