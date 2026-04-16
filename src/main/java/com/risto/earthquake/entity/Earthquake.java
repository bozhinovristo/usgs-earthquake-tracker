package com.risto.earthquake.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "earthquakes")
public class Earthquake {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_id", unique = true)
    private String externalId;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal magnitude;

    @Column(name = "mag_type", length = 20)
    private String magType;

    @Column(length = 255)
    private String place;

    @Column(length = 500)
    private String title;

    @Column(name = "event_time", nullable = false)
    private Instant time;

    @Column
    private Double longitude;

    @Column
    private Double latitude;

    @Column
    private Double depth;

    public Earthquake() {
    }

    public Earthquake(String externalId, BigDecimal magnitude, String magType, String place,
                      String title, Instant time, Double longitude, Double latitude, Double depth) {
        this.externalId = externalId;
        this.magnitude = magnitude;
        this.magType = magType;
        this.place = place;
        this.title = title;
        this.time = time;
        this.longitude = longitude;
        this.latitude = latitude;
        this.depth = depth;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getExternalId() { return externalId; }

    public BigDecimal getMagnitude() { return magnitude; }

    public String getMagType() { return magType; }

    public String getPlace() { return place; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Instant getTime() { return time; }
    public void setTime(Instant time) { this.time = time; }

    public Double getLongitude() { return longitude; }

    public Double getLatitude() { return latitude; }

    public Double getDepth() { return depth; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Earthquake that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
