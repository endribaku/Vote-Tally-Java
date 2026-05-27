package com.votetally.pipeline.workers;

/**
 * A pipeline worker is just a {@code Runnable} that consumes ballots
 * from the queue until it sees a {@link #POISON} sentinel.
 *
 * <p>The producer pushes one {@code POISON} per worker after EOF so that
 * every worker exits cleanly. {@link #POISON} is a {@code new String(...)}
 * so it has a distinct identity from any real ballot line — workers
 * compare with {@code ==}, not {@code equals}.
 */
public interface Worker extends Runnable {
    String POISON = new String("EOF");
}
