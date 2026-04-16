CREATE TABLE earthquakes (
    id           BIGSERIAL PRIMARY KEY,
    external_id  VARCHAR(255) UNIQUE,
    magnitude    NUMERIC(5, 2) NOT NULL,
    mag_type     VARCHAR(20),
    place        VARCHAR(255),
    title        VARCHAR(500),
    event_time   TIMESTAMP WITH TIME ZONE NOT NULL,
    longitude    DOUBLE PRECISION,
    latitude     DOUBLE PRECISION,
    depth        DOUBLE PRECISION
);

CREATE INDEX idx_earthquakes_event_time ON earthquakes (event_time DESC);
