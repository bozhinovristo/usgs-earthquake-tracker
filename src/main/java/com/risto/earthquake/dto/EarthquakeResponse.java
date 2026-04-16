package com.risto.earthquake.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record EarthquakeResponse(
        Long id,
        String externalId,
        BigDecimal magnitude,
        String magType,
        String place,
        String title,
        Instant time,
        Double longitude,
        Double latitude,
        Double depth
) {
}
