package com.votetally.pipeline.workers;

import com.votetally.domain.BallotRecord;
import com.votetally.domain.LocalStats;
import com.votetally.domain.Stats;
import com.votetally.parser.BallotParser;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * {@code threadlocal} sync mode: each worker keeps a private {@link LocalStats},
 * folds ballots into it lock-free, and merges into the shared {@link Stats}
 * every {@link #MERGE_INTERVAL} ballots. No outer synchronization on the hot
 * loop — same lock-free pattern as the C/OpenMP version.
 */
public class ThreadLocalWorker implements Worker {

    private static final int MERGE_INTERVAL = 20_000;

    private final BlockingQueue<String> queue;
    private final Stats                 shared;
    private final AtomicLong            processed;
    private final AtomicBoolean         stop;
    private final int                   chunkSize;

    public ThreadLocalWorker(BlockingQueue<String> queue, Stats shared,
                             AtomicLong processed, AtomicBoolean stop,
                             int chunkSize) {
        this.queue     = queue;
        this.shared    = shared;
        this.processed = processed;
        this.stop      = stop;
        this.chunkSize = Math.max(1, chunkSize);
    }

    @Override
    public void run() {
        LocalStats   local = new LocalStats();
        List<String> batch = new ArrayList<>(chunkSize);
        long         since = 0;
        boolean      done  = false;

        try {
            while (!done && !stop.get()) {
                batch.clear();
                batch.add(queue.take());
                queue.drainTo(batch, chunkSize - 1);

                long counted = 0;
                int  poisons = 0;
                for (String line : batch) {
                    if (line == POISON) { poisons++; continue; }
                    BallotRecord rec = BallotParser.parse(line);
                    if (rec != null) local.addRecord(rec);
                    else             local.invalidIncrement();
                    counted++;
                }
                if (counted > 0) {
                    processed.addAndGet(counted);
                    since += counted;
                    if (since >= MERGE_INTERVAL) {
                        shared.mergeFrom(local);
                        local.reset();
                        since = 0;
                    }
                }
                if (poisons > 0) {
                    done = true;
                    // Return extras so every other worker also sees one.
                    for (int i = 1; i < poisons; i++) queue.put(POISON);
                }
            }
            shared.mergeFrom(local);   // final flush
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            try { shared.mergeFrom(local); } catch (RuntimeException ignored) {}
        }
    }
}
