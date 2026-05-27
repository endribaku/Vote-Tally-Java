package com.votetally.domain;

import java.util.Locale;

/**
 * How a worker thread keeps the aggregated tally consistent.
 *
 * <p>The four modes map cleanly onto the OpenMP concepts from the course
 * textbook chapter 5, but use Java's java.util.concurrent primitives:
 *
 * <ul>
 *   <li>{@code THREADLOCAL} – each worker keeps a private {@link LocalStats};
 *       its results are merged into the shared snapshot every
 *       MERGE_INTERVAL ballots. Same idea as OpenMP's threadprivate
 *       reduction pattern.</li>
 *   <li>{@code ATOMIC} – all workers update one shared {@link Stats}
 *       using lock-free atomic operations on {@code AtomicLong}s and
 *       {@code ConcurrentHashMap.merge}. Maps to {@code #pragma omp atomic}.</li>
 *   <li>{@code SYNCHRONIZED} – one shared Stats, each record update wrapped
 *       in a {@code synchronized} block. Maps to {@code #pragma omp critical}.</li>
 *   <li>{@code LOCK} – one shared Stats, each record update wrapped in
 *       {@code ReentrantLock.lock()}/{@code unlock()}. Maps to {@code omp_lock_t}.</li>
 * </ul>
 *
 * <p>All four produce identical tallies; the comparison is about the
 * <em>cost</em> of each mechanism under heavy contention.
 */
public enum SyncMode {
    THREADLOCAL,
    ATOMIC,
    SYNCHRONIZED,
    LOCK;

    public String wire() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static SyncMode parse(String s) {
        if (s == null) return THREADLOCAL;
        return switch (s.trim().toLowerCase(Locale.ROOT)) {
            case "threadlocal"   -> THREADLOCAL;
            case "atomic"        -> ATOMIC;
            case "synchronized", "critical" -> SYNCHRONIZED;
            case "lock", "locks", "reentrantlock" -> LOCK;
            default -> THREADLOCAL;
        };
    }
}
