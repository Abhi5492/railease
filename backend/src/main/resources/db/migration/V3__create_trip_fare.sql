-- Flyway migration V3: trips (a train running on a date) and fares.

-- A trip is ONE run of a train on ONE date. Bookings will attach to trips, never
-- to trains: seat 23 can be booked on 1 Aug and free on 2 Aug.
CREATE TABLE trip (
    id          BIGSERIAL PRIMARY KEY,
    train_id    BIGINT      NOT NULL REFERENCES train(id),
    travel_date DATE        NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',   -- SCHEDULED, CANCELLED
    UNIQUE (train_id, travel_date)   -- a train runs at most once per day
);

-- Search filters trips by date.
CREATE INDEX idx_trip_travel_date ON trip(travel_date);

-- Price for a class of travel between two stops of a train's route (by sequence).
-- NUMERIC, never float: money must be exact (0.1 + 0.2 must equal 0.3).
CREATE TABLE fare (
    id            BIGSERIAL PRIMARY KEY,
    train_id      BIGINT        NOT NULL REFERENCES train(id),
    class_type    VARCHAR(20)   NOT NULL,
    from_sequence INT           NOT NULL,
    to_sequence   INT           NOT NULL,
    amount        NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    CHECK (from_sequence < to_sequence),
    UNIQUE (train_id, class_type, from_sequence, to_sequence)
);
