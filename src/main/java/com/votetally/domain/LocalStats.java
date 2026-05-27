package com.votetally.domain;

import java.util.HashMap;
import java.util.Map;

/**
 * Plain, non-thread-safe tally for use by one worker thread at a time.
 *
 * <p>The threadlocal sync mode gives each worker a private {@code LocalStats},
 * folds ballots into it without any synchronization, then merges it into the
 * shared {@link Stats} every MERGE_INTERVAL ballots. Because only the owning
 * thread ever touches a {@code LocalStats} instance, plain {@code long}
 * counters and plain {@code HashMap} are safe and cheap.
 */
public class LocalStats {

    public long total;
    public long invalid;
    public final long[] hourHist = new long[24];
    public final Map<String, Long> candidates = new HashMap<>();
    public final Map<String, Long> regions    = new HashMap<>();
    public final Map<String, Long> stations   = new HashMap<>();

    public void addRecord(BallotRecord rec) {
        total++;
        if (rec.hour() >= 0 && rec.hour() < 24)
            hourHist[rec.hour()]++;
        candidates.merge(rec.candidate(), 1L, Long::sum);
        regions.merge(rec.region(),       1L, Long::sum);
        stations.merge(rec.station(),     1L, Long::sum);
    }

    public void invalidIncrement() {
        invalid++;
    }

    public void reset() {
        total = 0;
        invalid = 0;
        java.util.Arrays.fill(hourHist, 0L);
        candidates.clear();
        regions.clear();
        stations.clear();
    }
}
