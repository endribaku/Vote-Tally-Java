package com.votetally.domain;

/**
 * One parsed ballot from the input CSV. Immutable record by design — no
 * shared mutable state passes between threads via {@code BallotRecord}.
 */
public record BallotRecord(
        String station,
        String region,
        String candidate,
        int    hour
) {}
