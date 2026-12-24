package com.abhishek.railease.booking;

/** M3 only uses CONFIRMED and CANCELLED. PENDING and FAILED arrive with payments (M7). */
public enum BookingStatus {
    CONFIRMED,
    CANCELLED
}
