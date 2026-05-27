package com.votetally.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Thread-safe shared tally. Uses {@code AtomicLong} for scalar counters and
 * {@code ConcurrentHashMap.merge} for the candidate / region / station maps,
 * so the {@link #addAtomic} path is fully lock-free.
 *
 * <p>The {@code SYNCHRONIZED} and {@code LOCK} sync modes <em>also</em> call
 * {@link #addAtomic}, but each call from those modes is wrapped in their own
 * outer mutex. Their throughput is therefore strictly lower than the atomic
 * mode's, because lock acquisition adds cost even when the inner operation is
 * already lock-free — exactly the comparison the textbook §5.8.10 ("critical,
 * atomic, or locks?") is making.
 */
public class Stats {

    private final AtomicLong       total      = new AtomicLong();
    private final AtomicLong       invalid    = new AtomicLong();
    private final AtomicLongArray  hourHist   = new AtomicLongArray(24);

    private final ConcurrentHashMap<String, Long> candidates = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> regions    = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> stations   = new ConcurrentHashMap<>();

    /** Lock-free record update used by ATOMIC mode and as the inner work of
     *  SYNCHRONIZED / LOCK modes (those wrap this in their own mutex). */
    public void addAtomic(BallotRecord rec) {
        total.incrementAndGet();
        if (rec.hour() >= 0 && rec.hour() < 24)
            hourHist.incrementAndGet(rec.hour());
        candidates.merge(rec.candidate(), 1L, Long::sum);
        regions.merge(rec.region(),       1L, Long::sum);
        stations.merge(rec.station(),     1L, Long::sum);
    }

    public void invalidIncrement() {
        invalid.incrementAndGet();
    }

    /** Fold a thread's private tally into the shared one, lock-free. */
    public void mergeFrom(LocalStats src) {
        total.addAndGet(src.total);
        invalid.addAndGet(src.invalid);
        for (int h = 0; h < 24; h++)
            if (src.hourHist[h] != 0)
                hourHist.addAndGet(h, src.hourHist[h]);
        src.candidates.forEach((k, v) -> candidates.merge(k, v, Long::sum));
        src.regions   .forEach((k, v) -> regions   .merge(k, v, Long::sum));
        src.stations  .forEach((k, v) -> stations  .merge(k, v, Long::sum));
    }

    /** Wipe the tally to zero — used when restarting the pipeline. */
    public void clear() {
        total.set(0);
        invalid.set(0);
        for (int h = 0; h < 24; h++) hourHist.set(h, 0);
        candidates.clear();
        regions.clear();
        stations.clear();
    }

    /* ----- snapshot accessors (used by the JSON layer) ----- */

    public long getTotal()    { return total.get(); }
    public long getInvalid()  { return invalid.get(); }

    public long[] hourHistSnapshot() {
        long[] out = new long[24];
        for (int h = 0; h < 24; h++) out[h] = hourHist.get(h);
        return out;
    }

    public List<Entry> candidatesRanked(int limit) { return ranked(candidates, limit); }
    public List<Entry> regionsRanked(int limit)    { return ranked(regions,    limit); }
    public List<Entry> stationsRanked(int limit)   { return ranked(stations,   limit); }

    private static List<Entry> ranked(Map<String, Long> map, int limit) {
        List<Entry> out = new ArrayList<>(map.size());
        map.forEach((k, v) -> out.add(new Entry(k, v)));
        out.sort(Comparator.comparingLong((Entry e) -> e.count).reversed());
        if (limit > 0 && out.size() > limit)
            return out.subList(0, limit);
        return out;
    }

    public record Entry(String name, long count) {}
}
