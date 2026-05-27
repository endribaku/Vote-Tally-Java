package com.votetally.pipeline.workers;

import com.votetally.domain.BallotRecord;
import com.votetally.domain.Stats;
import com.votetally.parser.BallotParser;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * {@code lock} sync mode: shared {@link Stats}, every record update wrapped
 * in {@link ReentrantLock#lock()} / {@link ReentrantLock#unlock()}. Maps to
 * OpenMP's {@code omp_lock_t}.
 *
 * <p>Functionally equivalent to {@link SynchronizedWorker}, but uses the
 * explicit lock API rather than the {@code synchronized} keyword. The
 * dashboard demonstrates that both mechanisms perform essentially the same
 * under contention.
 */
public class LockWorker implements Worker {

    private final BlockingQueue<String> queue;
    private final Stats                 shared;
    private final ReentrantLock         lock;
    private final AtomicLong            processed;
    private final AtomicBoolean         stop;
    private final int                   chunkSize;

    public LockWorker(BlockingQueue<String> queue, Stats shared,
                      ReentrantLock lock, AtomicLong processed,
                      AtomicBoolean stop, int chunkSize) {
        this.queue     = queue;
        this.shared    = shared;
        this.lock      = lock;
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
                    lock.lock();
                    try {
                        if (rec != null) shared.addAtomic(rec);
                        else             shared.invalidIncrement();
                    } finally {
                        lock.unlock();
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
