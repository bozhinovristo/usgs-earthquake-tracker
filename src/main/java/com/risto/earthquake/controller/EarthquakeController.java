package com.risto.earthquake.controller;

import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.service.EarthquakeService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/earthquakes")
public class EarthquakeController {

    private final EarthquakeService service;

    public EarthquakeController(EarthquakeService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<EarthquakeResponse>> getAll(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant after) {
        List<EarthquakeResponse> result = (after == null)
                ? service.findAll()
                : service.findAfter(after);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/refresh")
    public ResponseEntity<List<EarthquakeResponse>> refresh() {
        return ResponseEntity.ok(service.refreshEarthquakes());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
