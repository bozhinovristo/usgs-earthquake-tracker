package com.risto.earthquake.mapper;

import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.dto.usgs.UsgsFeature;
import com.risto.earthquake.dto.usgs.UsgsGeometry;
import com.risto.earthquake.dto.usgs.UsgsProperties;
import com.risto.earthquake.entity.Earthquake;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EarthquakeMapperTest {

    private final EarthquakeMapper mapper = new EarthquakeMapper();

    @Test
    void toEntity_returnsNull_whenFeatureOrPropertiesMissing() {
        assertThat(mapper.toEntity(null)).isNull();
        assertThat(mapper.toEntity(new UsgsFeature("x", null, null))).isNull();
    }

    @Test
    void toEntity_returnsNull_whenRequiredFieldsMissing() {
        UsgsFeature missingMag = new UsgsFeature(
                "eq-1",
                new UsgsProperties(null, "Place", 1700000000000L, "Title", "ml"),
                new UsgsGeometry("Point", List.of(1.0, 2.0, 3.0))
        );
        UsgsFeature missingTime = new UsgsFeature(
                "eq-2",
                new UsgsProperties(new BigDecimal("3.1"), "Place", null, "Title", "ml"),
                new UsgsGeometry("Point", List.of(1.0, 2.0, 3.0))
        );

        assertThat(mapper.toEntity(missingMag)).isNull();
        assertThat(mapper.toEntity(missingTime)).isNull();
    }

    @Test
    void toEntity_mapsAllCoreFieldsAndCoordinates() {
        UsgsFeature feature = new UsgsFeature(
                "eq-3",
                new UsgsProperties(new BigDecimal("4.5"), "Skopje", 1700000000000L, "M 4.5 - Skopje", "mw"),
                new UsgsGeometry("Point", List.of(21.43, 41.99, 8.7))
        );

        Earthquake mapped = mapper.toEntity(feature);

        assertThat(mapped).isNotNull();
        assertThat(mapped.getExternalId()).isEqualTo("eq-3");
        assertThat(mapped.getMagnitude()).isEqualByComparingTo("4.5");
        assertThat(mapped.getMagType()).isEqualTo("mw");
        assertThat(mapped.getPlace()).isEqualTo("Skopje");
        assertThat(mapped.getTitle()).isEqualTo("M 4.5 - Skopje");
        assertThat(mapped.getTime()).isEqualTo(Instant.ofEpochMilli(1700000000000L));
        assertThat(mapped.getLongitude()).isEqualTo(21.43);
        assertThat(mapped.getLatitude()).isEqualTo(41.99);
        assertThat(mapped.getDepth()).isEqualTo(8.7);
    }

    @Test
    void toEntity_setsDepthNull_whenOnlyTwoCoordinatesExist() {
        UsgsFeature feature = new UsgsFeature(
                "eq-4",
                new UsgsProperties(new BigDecimal("3.0"), "Place", 1700000000000L, "Title", "ml"),
                new UsgsGeometry("Point", List.of(10.0, 20.0))
        );

        Earthquake mapped = mapper.toEntity(feature);

        assertThat(mapped).isNotNull();
        assertThat(mapped.getLongitude()).isEqualTo(10.0);
        assertThat(mapped.getLatitude()).isEqualTo(20.0);
        assertThat(mapped.getDepth()).isNull();
    }

    @Test
    void toResponse_mapsEntityFieldsToResponse() {
        Earthquake entity = new Earthquake(
                "eq-5",
                new BigDecimal("2.9"),
                "ml",
                "Place",
                "Title",
                Instant.parse("2026-04-01T00:00:00Z"),
                1.1,
                2.2,
                3.3
        );
        entity.setId(10L);

        EarthquakeResponse response = mapper.toResponse(entity);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.externalId()).isEqualTo("eq-5");
        assertThat(response.magnitude()).isEqualByComparingTo("2.9");
        assertThat(response.magType()).isEqualTo("ml");
        assertThat(response.place()).isEqualTo("Place");
        assertThat(response.title()).isEqualTo("Title");
        assertThat(response.time()).isEqualTo(Instant.parse("2026-04-01T00:00:00Z"));
        assertThat(response.longitude()).isEqualTo(1.1);
        assertThat(response.latitude()).isEqualTo(2.2);
        assertThat(response.depth()).isEqualTo(3.3);
    }
}
