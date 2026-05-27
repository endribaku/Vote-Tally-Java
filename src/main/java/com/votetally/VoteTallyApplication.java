package com.votetally;

import com.votetally.datagen.BallotGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import java.nio.file.Path;

/**
 * Entry point.
 *
 * <p>Usage:
 * <pre>
 *   # serve mode (default) — starts the live web dashboard on :8080
 *   java -jar votetally.jar [data/big.csv]
 *
 *   # generate mode — synthesises a CSV file of synthetic ballots
 *   java -jar votetally.jar generate &lt;count&gt; &lt;outfile&gt;
 * </pre>
 */
@SpringBootApplication
@EnableConfigurationProperties(VoteTallyProperties.class)
public class VoteTallyApplication {

    public static void main(String[] args) {
        // One-shot generator mode is handled before Spring even starts up,
        // because we don't need the whole web context for it.
        if (args.length >= 1 && args[0].equals("generate")) {
            if (args.length != 3) {
                System.err.println("usage: generate <count> <outfile>");
                System.exit(2);
            }
            long count = Long.parseLong(args[1]);
            Path  out  = Path.of(args[2]);
            try {
                long t0 = System.nanoTime();
                BallotGenerator.generate(out, count, 20260524L);
                double secs = (System.nanoTime() - t0) / 1e9;
                System.out.printf("Generated %,d ballots -> %s (%.3f s)%n",
                                  count, out, secs);
            } catch (Exception e) {
                System.err.println("error: " + e.getMessage());
                System.exit(1);
            }
            return;
        }

        // If the first positional argument looks like a file path (not a
        // Spring `--key=value` flag), rewrite it into the standard
        // override for our ballot-file property.
        String[] springArgs = args;
        if (args.length >= 1 && !args[0].startsWith("--")) {
            springArgs = new String[args.length];
            springArgs[0] = "--votetally.ballot-file=" + args[0];
            System.arraycopy(args, 1, springArgs, 1, args.length - 1);
        }

        SpringApplication.run(VoteTallyApplication.class, springArgs);
    }
}
