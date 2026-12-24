-- Flyway migration V2: stations and each train's ordered route.

-- A railway station. 'code' is the short public identifier ('NDLS', 'BCT').
CREATE TABLE station (
    id   BIGSERIAL PRIMARY KEY,
    code VARCHAR(10)  UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    city VARCHAR(100) NOT NULL
);

-- One stop on a train's route. This is the junction between train and station
-- (many-to-many) that carries its OWN data: the order of the stop and its timings.
-- Search works by comparing 'sequence': a train goes A -> B if seq(A) < seq(B).
CREATE TABLE route_station (
    id             BIGSERIAL PRIMARY KEY,
    train_id       BIGINT  NOT NULL REFERENCES train(id),
    station_id     BIGINT  NOT NULL REFERENCES station(id),
    sequence       INT     NOT NULL CHECK (sequence > 0),   -- 1, 2, 3 ... order of stops
    distance_km    INT     NOT NULL CHECK (distance_km >= 0), -- from the origin station
    arrival_time   TIME,                                     -- NULL at the origin
    departure_time TIME,                                     -- NULL at the destination
    UNIQUE (train_id, sequence),     -- no two stops share a position
    UNIQUE (train_id, station_id)    -- a train visits a station at most once
);

-- Search looks up "which trains stop at station X?" — that filters by station_id.
-- (train_id is already the leading column of the UNIQUE indexes above.)
CREATE INDEX idx_route_station_station ON route_station(station_id);
