package com.drivepro.app.converter;

import com.drivepro.app.enums.LicenseType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Converter JPA para LicenseType.
 *
 * Problema: PostgreSQL define el tipo como license_type con valores 'A-I','A-IIa','A-IIb'
 * pero Java no permite guión en nombres de enum, por lo que usamos A_I, A_IIa, A_IIb.
 *
 * Este converter traduce automáticamente en ambas direcciones para TODOS los campos
 * de tipo LicenseType en todas las entidades (autoApply = true).
 */
@Converter(autoApply = true)
public class LicenseTypeConverter implements AttributeConverter<LicenseType, String> {

    @Override
    public String convertToDatabaseColumn(LicenseType attribute) {
        if (attribute == null) return null;
        return attribute.getDbValue();   // A_I → "A-I"
    }

    @Override
    public LicenseType convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) return null;
        return LicenseType.fromDbValue(dbData);   // "A-I" → A_I
    }
}
