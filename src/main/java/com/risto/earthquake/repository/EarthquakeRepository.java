package com.risto.earthquake.repository;

import com.risto.earthquake.entity.Earthquake;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface EarthquakeRepository extends JpaRepository<Earthquake, Long> {

    List<Earthquake> findAllByOrderByTimeDesc();

    List<Earthquake> findAllByTimeAfterOrderByTimeDesc(Instant after);
}
