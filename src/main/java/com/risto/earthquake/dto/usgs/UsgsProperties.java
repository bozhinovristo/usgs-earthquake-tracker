package com.risto.earthquake.dto.usgs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsgsProperties(
        BigDecimal mag,
        String place,
        Long time,
        String title,
        String magType
) {
}
