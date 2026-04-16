package com.risto.earthquake.service;

import com.risto.earthquake.client.UsgsEarthquakeClient;
import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.dto.usgs.UsgsFeature;
import com.risto.earthquake.dto.usgs.UsgsGeometry;
import com.risto.earthquake.dto.usgs.UsgsProperties;
import com.risto.earthquake.dto.usgs.UsgsResponse;
import com.risto.earthquake.entity.Earthquake;
import com.risto.earthquake.exception.EarthquakeFetchException;
import com.risto.earthquake.exception.EarthquakeNotFoundException;
import com.risto.earthquake.repository.EarthquakeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class EarthquakeServiceIntegrationTest {

    @Autowired
    private EarthquakeService service;

    @Autowired
    private EarthquakeRepository repository;

    @MockBean
    private UsgsEarthquakeClient usgsClient;

    @BeforeEach
    void setUp() {
        repository.deleteAll();
    }

    @Test
    void refresh_savesOnlyEarthquakesAboveMagnitudeThreshold() {
        when(usgsClient.fetchLatest()).thenReturn(response(
                feature("eq1", "3.5", "Tokyo", 1700000000000L, "M 3.5 - Tokyo", "ml", 139.6917, 35.6895, 10.0),
                feature("eq2", "1.2", "Los Angeles", 1700000100000L, "M 1.2 - LA", "ml", -118.2437, 34.0522, 5.0),
                feature("eq3", "2.5", "Skopje", 1700000200000L, "M 2.5 - Skopje", "ml", 21.4254, 41.9981, 8.0)
        ));

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(EarthquakeResponse::externalId)
                .containsExactlyInAnyOrder("eq1", "eq3");
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void refresh_wipesExistingRecordsBeforeInserting() {
        repository.save(new Earthquake("stale", new BigDecimal("4.0"), "ml", "Old",
                "Old quake", Instant.parse("2020-01-01T00:00:00Z"), 0.0, 0.0, 0.0));
        assertThat(repository.count()).isEqualTo(1);

        when(usgsClient.fetchLatest()).thenReturn(response(
                feature("fresh", "5.0", "New Place", 1700000000000L, "M 5.0", "mw", 10.0, 20.0, 15.0)
        ));

        service.refreshEarthquakes();

        List<Earthquake> stored = repository.findAll();
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getExternalId()).isEqualTo("fresh");
    }

    @Test
    void refresh_skipsMalformedFeaturesAndContinues() {
        when(usgsClient.fetchLatest()).thenReturn(response(
                feature("good", "3.0", "Somewhere", 1700000000000L, "M 3.0", "ml", 1.0, 2.0, 3.0),
                new UsgsFeature(
                        "no-mag",
                        new UsgsProperties(null, "Nowhere", 1700000100000L, "Broken", "ml"),
                        new UsgsGeometry("Point", List.of(1.0, 2.0, 3.0))
                ),
                new UsgsFeature(
                        "no-time",
                        new UsgsProperties(new BigDecimal("4.0"), "Nowhere", null, "Broken", "ml"),
                        new UsgsGeometry("Point", List.of(1.0, 2.0, 3.0))
                )
        ));

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).externalId()).isEqualTo("good");
    }

    @Test
    void refresh_emptyFeaturesResultsInNoStoredRecords() {
        when(usgsClient.fetchLatest()).thenReturn(response());

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        assertThat(result).isEmpty();
        assertThat(repository.count()).isZero();
    }

    @Test
    void refresh_whenUsgsFails_throwsFetchExceptionAndLeavesDataUntouched() {
        repository.save(new Earthquake("existing", new BigDecimal("3.0"), "ml", "Place",
                "Title", Instant.parse("2023-01-01T00:00:00Z"), 0.0, 0.0, 0.0));

        when(usgsClient.fetchLatest()).thenThrow(new EarthquakeFetchException("Failed to fetch earthquake data from USGS"));

        assertThatThrownBy(() -> service.refreshEarthquakes())
                .isInstanceOf(EarthquakeFetchException.class);

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void findAfter_returnsOnlyRecordsAfterGivenInstant() {
        Instant base = Instant.parse("2024-01-01T00:00:00Z");
        repository.save(new Earthquake("old", new BigDecimal("3.0"), "ml", "Old",
                "Old", base.minusSeconds(3600), 0.0, 0.0, 0.0));
        repository.save(new Earthquake("new", new BigDecimal("4.0"), "ml", "New",
                "New", base.plusSeconds(3600), 0.0, 0.0, 0.0));

        List<EarthquakeResponse> result = service.findAfter(base);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).externalId()).isEqualTo("new");
    }

    @Test
    void deleteById_whenRecordMissing_throwsNotFound() {
        assertThatThrownBy(() -> service.deleteById(9999L))
                .isInstanceOf(EarthquakeNotFoundException.class);
    }

    @Test
    void deleteById_removesExistingRecord() {
        Earthquake saved = repository.save(new Earthquake("del", new BigDecimal("3.0"), "ml", "P",
                "T", Instant.now(), 0.0, 0.0, 0.0));

        service.deleteById(saved.getId());

        assertThat(repository.existsById(saved.getId())).isFalse();
    }

    private static UsgsResponse response(UsgsFeature... features) {
        return new UsgsResponse("FeatureCollection", List.of(features));
    }

    private static UsgsFeature feature(String id,
                                       String magnitude,
                                       String place,
                                       Long time,
                                       String title,
                                       String magType,
                                       double longitude,
                                       double latitude,
                                       double depth) {
        return new UsgsFeature(
                id,
                new UsgsProperties(new BigDecimal(magnitude), place, time, title, magType),
                new UsgsGeometry("Point", List.of(longitude, latitude, depth))
        );
    }
}
