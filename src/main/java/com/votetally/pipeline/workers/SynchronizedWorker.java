package com.votetally.pipeline.workers;

import com.votetally.domain.BallotRecord;
import com.votetally.domain.Stats;
import com.votetally.parser.BallotParser;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * {@code synchronized} sync mode: shared {@link Stats}, every record update
 * wrapped in a {@code synchronized} block on a shared monitor object. Maps
 * to OpenMP's {@code #pragma omp critical}.
 *
 * <p>The monitor is a tiny dedicated {@code Object} (not the Stats instance
 * itself) so the lock isn't accidentally also used by other code paths.
 */
public class SynchronizedWorker implements Worker {

    private final BlockingQueue<String> queue;
    private final Stats                 shared;
    private final Object                monitor;
    private final AtomicLong            processed;
    private final AtomicBoolean         stop;
    private final int                   chunkSize;

    public SynchronizedWorker(BlockingQueue<String> queue, Stats shared,
                              Object monitor, AtomicLong processed,
                              AtomicBoolean stop, int chunkSize) {
        this.queue     = queue;
        this.shared    = shared;
        this.monitor   = monitor;
        this.processed = processed;
        this.stop      = stop;
        this.chunkSize = Math.max(1, chunkSize);
    }

    @Override
    public void run() {
        List<String> batch = new ArrayList<>(chunkSize);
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
                    synchronized (monitor) {
                        if (rec != null) shared.addAtomic(rec);
                        else             shared.invalidIncrement();
                    }
                    counted++;
                }
                if (counted > 0)
                    processed.addAndGet(counted);
                if (poisons > 0) {
                    done = true;
                    for (int i = 1; i < poisons; i++) queue.put(POISON);
                }
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
