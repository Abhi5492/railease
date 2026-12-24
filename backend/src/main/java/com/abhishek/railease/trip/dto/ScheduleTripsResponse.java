package com.abhishek.railease.trip.dto;

/** How many trips were created, and how many days already had one (skipped). */
public record ScheduleTripsResponse(int created, int skipped) {
}
