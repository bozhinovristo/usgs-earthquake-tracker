package com.risto.earthquake.service;

import com.risto.earthquake.client.UsgsEarthquakeClient;
import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.dto.usgs.UsgsFeature;
import com.risto.earthquake.dto.usgs.UsgsResponse;
import com.risto.earthquake.entity.Earthquake;
import com.risto.earthquake.exception.EarthquakeNotFoundException;
import com.risto.earthquake.mapper.EarthquakeMapper;
import com.risto.earthquake.repository.EarthquakeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
public class EarthquakeService {

    private static final Logger log = LoggerFactory.getLogger(EarthquakeService.class);

    private final UsgsEarthquakeClient usgsClient;
    private final EarthquakeRepository repository;
    private final EarthquakeMapper mapper;
    private final BigDecimal magnitudeThreshold;

    public EarthquakeService(UsgsEarthquakeClient usgsClient,
                             EarthquakeRepository repository,
                             EarthquakeMapper mapper,
                             @Value("${earthquake.magnitude-threshold:2.0}") BigDecimal magnitudeThreshold) {
        this.usgsClient = usgsClient;
        this.repository = repository;
        this.mapper = mapper;
        this.magnitudeThreshold = magnitudeThreshold;
    }

    /**
     * Fetches latest earthquakes from USGS, filters them by magnitude threshold,
     * wipes existing records, and saves the new ones. Returns the freshly persisted list.
     */
    @Transactional
    public List<EarthquakeResponse> refreshEarthquakes() {
        UsgsResponse response = usgsClient.fetchLatest();

        List<UsgsFeature> features = response.features() == null
                ? Collections.emptyList()
                : response.features();

        List<Earthquake> filtered = features.stream()
                .map(this::safelyMap)
                .filter(Objects::nonNull)
                .filter(e -> e.getMagnitude().compareTo(magnitudeThreshold) > 0)
                .toList();

        log.info("Refreshing earthquake store: {} incoming, {} pass the magnitude > {} filter",
                features.size(), filtered.size(), magnitudeThreshold);

        repository.deleteAllInBatch();
        List<Earthquake> saved = repository.saveAll(filtered);

        return saved.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<EarthquakeResponse> findAll() {
        return repository.findAllByOrderByTimeDesc().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EarthquakeResponse> findAfter(Instant after) {
        return repository.findAllByTimeAfterOrderByTimeDesc(after).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public void deleteById(Long id) {
        if (!repository.existsById(id)) {
            throw new EarthquakeNotFoundException(id);
        }
        repository.deleteById(id);
    }

    private Earthquake safelyMap(UsgsFeature feature) {
        try {
            Earthquake entity = mapper.toEntity(feature);
            if (entity == null) {
                log.warn("Skipping feature with missing required fields: id={}",
                        feature == null ? "null" : feature.id());
            }
            return entity;
        } catch (Exception ex) {
            log.warn("Skipping malformed feature id={}: {}",
                    feature == null ? "null" : feature.id(), ex.getMessage());
            return null;
        }
    }
}
