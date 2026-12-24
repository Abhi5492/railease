package com.abhishek.railease.train;

/**
 * Travel class of a coach. Stored in the DB as its NAME ("AC3"), not its position,
 * via @Enumerated(EnumType.STRING) — so reordering or adding values later is safe.
 */
public enum ClassType {
    SLEEPER,
    AC3,
    AC2,
    AC1
}
