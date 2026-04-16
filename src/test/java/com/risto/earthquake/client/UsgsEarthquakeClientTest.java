package com.risto.earthquake.client;

import com.risto.earthquake.dto.usgs.UsgsResponse;
import com.risto.earthquake.exception.EarthquakeFetchException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsgsEarthquakeClientTest {

    private static final String FEED_URL =
            "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/all_hour.geojson";

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private RestClient restClient;

    private UsgsEarthquakeClient client;

    @BeforeEach
    void setUp() {
        client = new UsgsEarthquakeClient(restClient, FEED_URL);
    }

    @Test
    void fetchLatest_returnsBodyWhenPresent() {
        UsgsResponse expected = new UsgsResponse("FeatureCollection", List.of());
        when(restClient.get().uri(FEED_URL).retrieve().body(UsgsResponse.class)).thenReturn(expected);

        UsgsResponse actual = client.fetchLatest();

        assertThat(actual).isSameAs(expected);
    }

    @Test
    void fetchLatest_whenBodyIsNull_throwsFetchException() {
        when(restClient.get().uri(FEED_URL).retrieve().body(UsgsResponse.class)).thenReturn(null);

        assertThatThrownBy(() -> client.fetchLatest())
                .isInstanceOf(EarthquakeFetchException.class)
                .hasMessageContaining("empty response body");
    }

    @Test
    void fetchLatest_whenRestClientFails_wrapsAsFetchException() {
        when(restClient.get().uri(FEED_URL).retrieve().body(UsgsResponse.class))
                .thenThrow(new RestClientException("timeout"));

        assertThatThrownBy(() -> client.fetchLatest())
                .isInstanceOf(EarthquakeFetchException.class)
                .hasMessageContaining("Failed to fetch earthquake data from USGS")
                .hasCauseInstanceOf(RestClientException.class);
    }
}
