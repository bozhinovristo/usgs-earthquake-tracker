package com.risto.earthquake.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "earthquake.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class EarthquakeRefreshScheduler {

    private static final Logger log = LoggerFactory.getLogger(EarthquakeRefreshScheduler.class);

    private final EarthquakeService service;

    public EarthquakeRefreshScheduler(EarthquakeService service) {
        this.service = service;
    }

    /**
     * Periodically refreshes the local earthquake store from USGS.
     * Defaults to every hour. Interval is configurable via earthquake.scheduler.interval-ms.
     */
    @Scheduled(fixedRateString = "${earthquake.scheduler.interval-ms:3600000}",
               initialDelayString = "${earthquake.scheduler.initial-delay-ms:5000}")
    public void refresh() {
        try {
            var result = service.refreshEarthquakes();
            log.info("Scheduled refresh complete. {} earthquakes stored.", result.size());
        } catch (Exception ex) {
            log.error("Scheduled refresh failed", ex);
        }
    }
}
