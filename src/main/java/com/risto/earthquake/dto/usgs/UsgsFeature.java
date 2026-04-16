package com.risto.earthquake.dto.usgs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsgsFeature(
        String id,
        UsgsProperties properties,
        UsgsGeometry geometry
) {
}
