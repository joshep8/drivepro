package com.drivepro.app.enums;

/**
 * Los nombres de los valores DEBEN coincidir exactamente con el tipo ENUM
 * definido en PostgreSQL: CREATE TYPE license_type AS ENUM ('A-I','A-IIa','A-IIb')
 *
 * Java no permite '-' en nombres de enum, por lo que usamos la anotación
 * @Override en toString() para devolver el valor correcto al guardarlo en BD,
 * y un converter JPA que traduce en ambas direcciones.
 *
 * Los valores del enum usan guión bajo internamente (A_I) pero el converter
 * los serializa con guión (A-I) al escribir/leer de PostgreSQL.
 */
public enum LicenseType {
    A_I("A-I"),
    A_IIa("A-IIa"),
    A_IIb("A-IIb");

    private final String dbValue;

    LicenseType(String dbValue) {
        this.dbValue = dbValue;
    }

    public String getDbValue() {
        return dbValue;
    }

    public static LicenseType fromDbValue(String value) {
        for (LicenseType lt : values()) {
            if (lt.dbValue.equals(value)) return lt;
        }
        throw new IllegalArgumentException("LicenseType desconocido: " + value);
    }
}
