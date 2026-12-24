package com.abhishek.railease.train;

/**
 * Result of an aggregate query: how many coaches and seats of one class a train has.
 * Filled by a JPQL "SELECT new ..." constructor expression, so the database does
 * the counting and we never load thousands of Seat entities just to call size().
 */
public record SeatCount(Long trainId, ClassType classType, long coaches, long seats) {
}
