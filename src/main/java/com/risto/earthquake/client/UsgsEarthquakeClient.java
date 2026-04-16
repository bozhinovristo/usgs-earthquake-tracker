package com.risto.earthquake.client;

import com.risto.earthquake.dto.usgs.UsgsResponse;
import com.risto.earthquake.exception.EarthquakeFetchException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class UsgsEarthquakeClient {

    private static final Logger log = LoggerFactory.getLogger(UsgsEarthquakeClient.class);

    private final RestClient restClient;
    private final String feedUrl;

    public UsgsEarthquakeClient(RestClient usgsRestClient,
                                @Value("${usgs.feed-url}") String feedUrl) {
        this.restClient = usgsRestClient;
        this.feedUrl = feedUrl;
    }

    public UsgsResponse fetchLatest() {
        log.info("Fetching latest earthquake data from USGS: {}", feedUrl);
        try {
            UsgsResponse response = restClient.get()
                    .uri(feedUrl)
                    .retrieve()
                    .body(UsgsResponse.class);

            if (response == null) {
                throw new EarthquakeFetchException("USGS returned an empty response body");
            }
            log.info("USGS returned {} features",
                    response.features() == null ? 0 : response.features().size());
            return response;
        } catch (RestClientException ex) {
            throw new EarthquakeFetchException("Failed to fetch earthquake data from USGS", ex);
        }
    }
}
