-- Flyway migration V4: bookings (M3 — the NAIVE version).
--
-- Deliberately missing: any constraint that stops two bookings holding the same
-- seat on the same trip. BookingService checks "is it free?" and then inserts,
-- and nothing stops two requests racing between those two steps. M4 adds the fix
-- (seat_trip_lock with PRIMARY KEY (trip_id, seat_id)) after we watch it fail.

-- One checkout: header data (who, which trip, which part of the route, total).
-- contact_email stands in for a user until login exists (M5 adds user_id).
CREATE TABLE booking (
    id             BIGSERIAL PRIMARY KEY,
    pnr            VARCHAR(10)   UNIQUE NOT NULL,   -- the 10-digit number on the ticket
    trip_id        BIGINT        NOT NULL REFERENCES trip(id),
    from_sequence  INT           NOT NULL,
    to_sequence    INT           NOT NULL,
    contact_email  VARCHAR(255)  NOT NULL,
    status         VARCHAR(20)   NOT NULL,          -- CONFIRMED, CANCELLED (PENDING/FAILED come with payments)
    total_amount   NUMERIC(10,2) NOT NULL,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CHECK (from_sequence < to_sequence)
);

-- One seat inside a booking, with the passenger sitting in it (header/lines pattern).
CREATE TABLE booking_seat (
    id               BIGSERIAL PRIMARY KEY,
    booking_id       BIGINT        NOT NULL REFERENCES booking(id),
    seat_id          BIGINT        NOT NULL REFERENCES seat(id),
    passenger_name   VARCHAR(100)  NOT NULL,
    passenger_age    INT           NOT NULL CHECK (passenger_age BETWEEN 1 AND 120),
    passenger_gender VARCHAR(10)   NOT NULL,        -- MALE, FEMALE, OTHER
    fare             NUMERIC(10,2) NOT NULL
);

-- "Which seats are booked on trip X?" joins booking_seat → booking by trip.
CREATE INDEX idx_booking_trip ON booking(trip_id);
CREATE INDEX idx_booking_email ON booking(contact_email);
CREATE INDEX idx_booking_seat_booking ON booking_seat(booking_id);
