package com.risto.earthquake.dto.usgs;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UsgsResponse(
        String type,
        List<UsgsFeature> features
) {
}
