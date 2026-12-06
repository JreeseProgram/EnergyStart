package com.energystart.prod.dto;

import java.time.LocalDateTime;

/**
 * Carries the editable fields of an energy meter reading.
 */
public record EnergyMeterReadingFieldsDTO(
        String id,
        String date,
        float usage,
        float cost,
        LocalDateTime createdAt
) {}
