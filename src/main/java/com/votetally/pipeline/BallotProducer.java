package com.votetally.pipeline;

import com.votetally.pipeline.workers.Worker;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Single-thread producer for the streaming pipeline. Reads ballots from a
 * CSV file, optionally rate-limits the producer side, and pushes each line
 * onto a bounded queue. When EOF is reached (or {@code stop} is set), the
 * producer pushes one {@link Worker#POISON} sentinel per worker so the
 * consumers can exit cleanly.
 */
public class BallotProducer implements Runnable {

    private final Path                  file;
    private final BlockingQueue<String> queue;
    private final int                   workerCount;
    private final int                   ratePerSec;
    private final AtomicBoolean         stop;

    public BallotProducer(Path file, BlockingQueue<String> queue,
                          int workerCount, int ratePerSec,
                          AtomicBoolean stop) {
        this.file        = file;
        this.queue       = queue;
        this.workerCount = workerCount;
        this.ratePerSec  = ratePerSec;
        this.stop        = stop;
    }

    @Override
    public void run() {
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int    lineNo    = 0;
            double perBallotNs = ratePerSec > 0 ? 1e9 / ratePerSec : 0.0;
            long   nextNs    = System.nanoTime();
            double accumNs   = 0.0;

            while (!stop.get() && (line = r.readLine()) != null) {
                lineNo++;
                if (lineNo == 1 && line.startsWith("station"))
                    continue;
                if (line.isEmpty())
                    continue;

                if (!offerBlocking(line))
                    break;

                if (perBallotNs > 0) {
                    nextNs  += (long)perBallotNs;
                    accumNs += perBallotNs;
                    if (accumNs >= 1_000_000.0) {     // batch sleeps at >=1 ms
                        long now   = System.nanoTime();
                        long delay = nextNs - now;
                        if (delay > 0) {
                            try {
                                Thread.sleep(delay / 1_000_000L,
                                             (int)(delay % 1_000_000L));
                            } catch (InterruptedException ie) {
                                Thread.currentThread().interrupt();
                                break;
                            }
                        } else if (delay < -500_000_000L) {
                            nextNs = now;             // fell behind; resync
                        }
                        accumNs = 0.0;
                    }
                }
            }
        } catch (IOException ioe) {
            // Errors here usually mean the file vanished mid-stream. The
            // workers still need to exit cleanly, so fall through to the
            // poison-pill push below.
            System.err.println("producer: " + ioe.getMessage());
        }

        // Push exactly one POISON per worker so each consumer exits.
        for (int i = 0; i < workerCount; i++) {
            try {
                queue.put(Worker.POISON);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    /** Push with backpressure, but poll the stop flag periodically. */
    private boolean offerBlocking(String item) {
        while (!stop.get()) {
            try {
                if (queue.offer(item, 100, TimeUnit.MILLISECONDS))
                    return true;
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }
}
