package com.risto.earthquake.mapper;

import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.dto.usgs.UsgsFeature;
import com.risto.earthquake.entity.Earthquake;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class EarthquakeMapper {

    public EarthquakeResponse toResponse(Earthquake entity) {
        return new EarthquakeResponse(
                entity.getId(),
                entity.getExternalId(),
                entity.getMagnitude(),
                entity.getMagType(),
                entity.getPlace(),
                entity.getTitle(),
                entity.getTime(),
                entity.getLongitude(),
                entity.getLatitude(),
                entity.getDepth()
        );
    }

    public Earthquake toEntity(UsgsFeature feature) {
        if (feature == null || feature.properties() == null) {
            return null;
        }
        var props = feature.properties();
        if (props.mag() == null || props.time() == null) {
            return null;
        }

        Double longitude = null;
        Double latitude = null;
        Double depth = null;
        if (feature.geometry() != null && feature.geometry().coordinates() != null
                && feature.geometry().coordinates().size() >= 2) {
            var coords = feature.geometry().coordinates();
            longitude = coords.get(0);
            latitude = coords.get(1);
            if (coords.size() >= 3) {
                depth = coords.get(2);
            }
        }

        return new Earthquake(
                feature.id(),
                props.mag(),
                props.magType(),
                props.place(),
                props.title(),
                Instant.ofEpochMilli(props.time()),
                longitude,
                latitude,
                depth
        );
    }
}
