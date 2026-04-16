package com.risto.earthquake.service;

import com.risto.earthquake.client.UsgsEarthquakeClient;
import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.dto.usgs.UsgsFeature;
import com.risto.earthquake.dto.usgs.UsgsGeometry;
import com.risto.earthquake.dto.usgs.UsgsProperties;
import com.risto.earthquake.dto.usgs.UsgsResponse;
import com.risto.earthquake.entity.Earthquake;
import com.risto.earthquake.exception.EarthquakeNotFoundException;
import com.risto.earthquake.mapper.EarthquakeMapper;
import com.risto.earthquake.repository.EarthquakeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EarthquakeServiceUnitTest {

    @Mock
    private UsgsEarthquakeClient usgsClient;

    @Mock
    private EarthquakeRepository repository;

    @Mock
    private EarthquakeMapper mapper;

    private EarthquakeService service;

    @BeforeEach
    void setUp() {
        service = new EarthquakeService(usgsClient, repository, mapper, new BigDecimal("2.0"));
    }

    @Test
    void refreshEarthquakes_filtersByMagnitudeAndPersistsOnlyValidOnes() {
        UsgsFeature high = feature("high");
        UsgsFeature low = feature("low");
        UsgsFeature malformed = feature("malformed");
        when(usgsClient.fetchLatest()).thenReturn(new UsgsResponse("FeatureCollection", List.of(high, low, malformed)));

        Earthquake highEntity = entity("high", "3.2");
        Earthquake lowEntity = entity("low", "1.7");
        when(mapper.toEntity(high)).thenReturn(highEntity);
        when(mapper.toEntity(low)).thenReturn(lowEntity);
        when(mapper.toEntity(malformed)).thenReturn(null);

        when(repository.saveAll(anyList())).thenReturn(List.of(highEntity));
        EarthquakeResponse response = response("high", "3.2");
        when(mapper.toResponse(highEntity)).thenReturn(response);

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        verify(repository).deleteAllInBatch();
        verify(repository).saveAll(argThat(saved -> {
            List<Earthquake> list = toList(saved);
            return list.size() == 1 && "high".equals(list.get(0).getExternalId());
        }));
        assertThat(result).containsExactly(response);
    }

    @Test
    void refreshEarthquakes_skipsMapperFailuresInsteadOfBreakingBatch() {
        UsgsFeature bad = feature("bad");
        when(usgsClient.fetchLatest()).thenReturn(new UsgsResponse("FeatureCollection", List.of(bad)));
        when(mapper.toEntity(bad)).thenThrow(new RuntimeException("bad feature"));
        when(repository.saveAll(anyList())).thenReturn(List.of());

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        verify(repository).saveAll(argThat(saved -> !saved.iterator().hasNext()));
        assertThat(result).isEmpty();
    }

    @Test
    void refreshEarthquakes_excludesMagnitudeExactlyAtThreshold() {
        UsgsFeature equal = feature("equal");
        UsgsFeature above = feature("above");
        when(usgsClient.fetchLatest()).thenReturn(new UsgsResponse("FeatureCollection", List.of(equal, above)));

        Earthquake equalEntity = entity("equal", "2.0");
        Earthquake aboveEntity = entity("above", "2.1");
        when(mapper.toEntity(equal)).thenReturn(equalEntity);
        when(mapper.toEntity(above)).thenReturn(aboveEntity);
        when(repository.saveAll(anyList())).thenReturn(List.of(aboveEntity));
        when(mapper.toResponse(aboveEntity)).thenReturn(response("above", "2.1"));

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        verify(repository).saveAll(argThat(saved -> {
            List<Earthquake> list = toList(saved);
            return list.size() == 1 && "above".equals(list.get(0).getExternalId());
        }));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).externalId()).isEqualTo("above");
    }

    @Test
    void refreshEarthquakes_whenFeaturesIsNull_savesNothing() {
        when(usgsClient.fetchLatest()).thenReturn(new UsgsResponse("FeatureCollection", null));
        when(repository.saveAll(anyList())).thenReturn(List.of());

        List<EarthquakeResponse> result = service.refreshEarthquakes();

        verify(repository).deleteAllInBatch();
        verify(repository).saveAll(argThat(saved -> !saved.iterator().hasNext()));
        assertThat(result).isEmpty();
    }

    @Test
    void findAfter_usesRepositoryAfterQueryAndMapsResults() {
        Instant after = Instant.parse("2026-04-01T00:00:00Z");
        Earthquake stored = entity("eq-1", "4.4");
        EarthquakeResponse mapped = response("eq-1", "4.4");
        when(repository.findAllByTimeAfterOrderByTimeDesc(after)).thenReturn(List.of(stored));
        when(mapper.toResponse(stored)).thenReturn(mapped);

        List<EarthquakeResponse> result = service.findAfter(after);

        assertThat(result).containsExactly(mapped);
    }

    @Test
    void findAll_usesRepositoryOrderByTimeDescAndMapsResults() {
        Earthquake first = entity("first", "4.1");
        Earthquake second = entity("second", "3.9");
        first.setId(1L);
        second.setId(2L);
        EarthquakeResponse firstMapped = response("first", "4.1");
        EarthquakeResponse secondMapped = response("second", "3.9");

        when(repository.findAllByOrderByTimeDesc()).thenReturn(List.of(first, second));
        when(mapper.toResponse(first)).thenReturn(firstMapped);
        when(mapper.toResponse(second)).thenReturn(secondMapped);

        List<EarthquakeResponse> result = service.findAll();

        assertThat(result).containsExactly(firstMapped, secondMapped);
    }

    @Test
    void deleteById_whenRecordDoesNotExist_throwsNotFound() {
        when(repository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteById(99L))
                .isInstanceOf(EarthquakeNotFoundException.class);
        verify(repository, never()).deleteById(99L);
    }

    @Test
    void deleteById_whenRecordExists_deletesRecord() {
        when(repository.existsById(12L)).thenReturn(true);

        service.deleteById(12L);

        verify(repository).deleteById(12L);
    }

    private static UsgsFeature feature(String id) {
        return new UsgsFeature(
                id,
                new UsgsProperties(new BigDecimal("3.0"), "Place", 1700000000000L, "Title", "ml"),
                new UsgsGeometry("Point", List.of(1.0, 2.0, 3.0))
        );
    }

    private static Earthquake entity(String externalId, String magnitude) {
        return new Earthquake(
                externalId,
                new BigDecimal(magnitude),
                "ml",
                "Place",
                "Title",
                Instant.parse("2026-04-01T00:00:00Z"),
                1.0,
                2.0,
                3.0
        );
    }

    private static EarthquakeResponse response(String externalId, String magnitude) {
        return new EarthquakeResponse(
                1L,
                externalId,
                new BigDecimal(magnitude),
                "ml",
                "Place",
                "Title",
                Instant.parse("2026-04-01T00:00:00Z"),
                1.0,
                2.0,
                3.0
        );
    }

    private static List<Earthquake> toList(Iterable<Earthquake> iterable) {
        List<Earthquake> result = new ArrayList<>();
        iterable.forEach(result::add);
        return result;
    }
}
