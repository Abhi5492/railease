package com.abhishek.railease.booking;

import com.abhishek.railease.train.ClassType;

/** Aggregate row: confirmed seats of one class on one trip. */
public record BookedCount(Long tripId, ClassType classType, long booked) {
}
