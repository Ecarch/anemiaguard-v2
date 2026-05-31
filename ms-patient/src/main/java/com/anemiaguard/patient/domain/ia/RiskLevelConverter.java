package com.anemiaguard.patient.domain.ia;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = false)
public class RiskLevelConverter implements AttributeConverter<RiskLevel, String> {

    @Override
    public String convertToDatabaseColumn(RiskLevel attribute) {
        return attribute == null ? null : attribute.name().toLowerCase();
    }

    @Override
    public RiskLevel convertToEntityAttribute(String dbData) {
        return dbData == null ? null : RiskLevel.valueOf(dbData.toUpperCase());
    }
}
