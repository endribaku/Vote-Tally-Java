package com.votetally;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

/**
 * Configuration knobs bound from {@code application.properties} (or
 * overridden on the command line, e.g.
 * {@code --votetally.ballot-file=data/big.csv}).
 */
@ConfigurationProperties("votetally")
public class VoteTallyProperties {

    private Path ballotFile     = Path.of("data/sample.csv");
    private int  defaultThreads = 6;
    private int  defaultRate    = 0;
    private int  queueCapacity  = 4096;

    public Path getBallotFile()     { return ballotFile; }
    public void setBallotFile(Path p) { this.ballotFile = p; }

    public int  getDefaultThreads()      { return defaultThreads; }
    public void setDefaultThreads(int t) { this.defaultThreads = t; }

    public int  getDefaultRate()      { return defaultRate; }
    public void setDefaultRate(int r) { this.defaultRate = r; }

    public int  getQueueCapacity()      { return queueCapacity; }
    public void setQueueCapacity(int q) { this.queueCapacity = q; }
}
