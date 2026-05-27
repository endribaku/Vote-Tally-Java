package com.votetally.domain;

import java.util.Locale;

/**
 * How many ballots a worker bulk-pops from the queue per round.
 *
 * <p>In the streaming pipeline there is no OpenMP parallel-for loop, so
 * the textbook static/dynamic/guided schedule kinds do not apply
 * literally. Their <em>moral equivalent</em> is the chunk size — the
 * smaller the chunk, the more often workers contend on the queue's
 * internal lock; the larger the chunk, the more amortised that cost is.
 */
public enum ScheduleChunk {
    SINGLE(1),
    BATCH(100),
    BULK(1000);

    public final int size;

    ScheduleChunk(int size) {
        this.size = size;
    }

    public String wire() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ScheduleChunk parse(String s) {
        if (s == null) return SINGLE;
        return switch (s.trim().toLowerCase(Locale.ROOT)) {
            case "single", "1"    -> SINGLE;
            case "batch",  "100"  -> BATCH;
            case "bulk",   "1000" -> BULK;
            default -> SINGLE;
        };
    }
}
