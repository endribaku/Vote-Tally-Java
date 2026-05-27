package com.votetally.pipeline;

import com.votetally.domain.Stats;
import com.votetally.domain.SyncMode;
import com.votetally.pipeline.workers.AtomicWorker;
import com.votetally.pipeline.workers.LockWorker;
import com.votetally.pipeline.workers.SynchronizedWorker;
import com.votetally.pipeline.workers.ThreadLocalWorker;
import com.votetally.pipeline.workers.Worker;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Lifecycle for the streaming pipeline: queue + producer thread + worker
 * pool + shared {@link Stats} + throughput sampler. Singleton — only one
 * pipeline runs at a time (a restart goes through stop → start).
 *
 * <p>The dashboard's POST /api/control endpoint stops the current pipeline
 * (if any) and starts a new one with the chosen config. Switching sync
 * modes at runtime is the headline interactive demo.
 */
@Service
public class PipelineService {

    private final Object  lifecycleLock = new Object();

    /* Live pipeline state — null when no pipeline is running. */
    private PipelineConfig          config;
    private Stats                   stats;
    private BlockingQueue<String>   queue;
    private AtomicLong              processed;
    private AtomicBoolean           stopFlag;
    private List<Thread>            workerThreads;
    private Thread                  producerThread;
    private Object                  syncMonitor;
    private ReentrantLock           reentrantLock;

    /* Throughput sampler — windowed delta of processed counter. */
    private long   lastSampleNanos;
    private long   lastSampleCount;
    private double lastBps;

    /* ------------- start / stop ------------- */

    public void start(PipelineConfig cfg) {
        synchronized (lifecycleLock) {
            if (config != null)
                throw new IllegalStateException(
                        "a pipeline is already running; call stop() first");

            this.config        = cfg;
            this.stats         = new Stats();
            this.queue         = new ArrayBlockingQueue<>(cfg.effectiveQueueCapacity());
            this.processed     = new AtomicLong();
            this.stopFlag      = new AtomicBoolean(false);
            this.syncMonitor   = new Object();
            this.reentrantLock = new ReentrantLock();

            this.lastSampleNanos = System.nanoTime();
            this.lastSampleCount = 0;
            this.lastBps         = 0.0;

            int n = Math.max(1, cfg.threads());
            int chunk = cfg.schedule() != null ? cfg.schedule().size : 1;

            workerThreads = new java.util.ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                Worker w = makeWorker(cfg.mode(), chunk);
                Thread  t = new Thread(w, "vt-worker-" + i);
                t.setDaemon(true);
                workerThreads.add(t);
                t.start();
            }

            producerThread = new Thread(
                    new BallotProducer(cfg.ballotFile(), queue, n,
                                       cfg.ratePerSec(), stopFlag),
                    "vt-producer");
            producerThread.setDaemon(true);
            producerThread.start();
        }
    }

    public void stop() {
        Thread       producerToJoin;
        List<Thread> workersToJoin;
        synchronized (lifecycleLock) {
            if (config == null)
                return;
            stopFlag.set(true);
            producerToJoin = producerThread;
            workersToJoin  = workerThreads;
            // Null the references early so a snapshot() taken during the
            // join just returns "not running" instead of stale data.
            config         = null;
            producerThread = null;
            workerThreads  = null;
        }

        // Wake any thread that's blocked on the queue (producer in
        // queue.put when full, workers in queue.take when empty) so they
        // can observe stopFlag and exit.
        if (producerToJoin != null) producerToJoin.interrupt();
        if (workersToJoin  != null) for (Thread t : workersToJoin) t.interrupt();

        try {
            if (producerToJoin != null)
                producerToJoin.join();
            if (workersToJoin != null)
                for (Thread t : workersToJoin) t.join();
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    @PreDestroy
    public void shutdown() {
        stop();
    }

    /* ------------- snapshot ------------- */

    public Snapshot snapshot() {
        synchronized (lifecycleLock) {
            if (config == null) {
                return new Snapshot(null, null, 0.0, false);
            }
            long now   = System.nanoTime();
            long count = processed.get();
            double dt  = (now - lastSampleNanos) / 1e9;
            if (dt >= 0.2) {
                lastBps         = (count - lastSampleCount) / dt;
                lastSampleNanos = now;
                lastSampleCount = count;
            }
            return new Snapshot(stats, config, lastBps, true);
        }
    }

    public boolean isRunning() {
        synchronized (lifecycleLock) {
            return config != null;
        }
    }

    /* ------------- helpers ------------- */

    private Worker makeWorker(SyncMode mode, int chunkSize) {
        return switch (mode) {
            case THREADLOCAL  -> new ThreadLocalWorker(
                    queue, stats, processed, stopFlag, chunkSize);
            case ATOMIC       -> new AtomicWorker(
                    queue, stats, processed, stopFlag, chunkSize);
            case SYNCHRONIZED -> new SynchronizedWorker(
                    queue, stats, syncMonitor, processed, stopFlag, chunkSize);
            case LOCK         -> new LockWorker(
                    queue, stats, reentrantLock, processed, stopFlag, chunkSize);
        };
    }

    /** What snapshot() returns: a (possibly null) Stats reference, current
     *  config, current ballots/sec, and a running flag. The caller (JSON
     *  layer) is responsible for shaping this into the wire format. */
    public record Snapshot(
            Stats          stats,
            PipelineConfig config,
            double         ballotsPerSec,
            boolean        running
    ) {}
}
