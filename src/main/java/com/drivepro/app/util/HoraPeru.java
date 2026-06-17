package com.drivepro.app.util;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/**
 * Fuente única de la hora actual en Perú (UTC-5).
 * Usar HoraPeru.now() en lugar de OffsetDateTime.now() en todo el proyecto.
 */
public final class HoraPeru {

    public static final ZoneOffset OFFSET = ZoneOffset.of("-05:00");
    public static final ZoneId ZONE = ZoneId.of("America/Lima");

    private HoraPeru() {}

    /** Hora actual en Perú (UTC-5). */
    public static OffsetDateTime now() {
        return OffsetDateTime.now(OFFSET);
    }
}
