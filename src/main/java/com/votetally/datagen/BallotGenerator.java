package com.votetally.datagen;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Synthetic ballot generator. Produces a CSV file with the same realistic
 * distributions as the C reference project so the Java analyzer can be
 * benchmarked against comparable data.
 *
 * <ul>
 *   <li>6 candidates with skewed support (40/30/15/10/3.5/1.5 %)</li>
 *   <li>30 regions, capital city ~25 %, long tail</li>
 *   <li>5,000 polling stations, each assigned to a region by
 *       population-weighted draw</li>
 *   <li>Morning + evening turnout peaks, midday lull,
 *       polls closed outside 07:00-20:00</li>
 * </ul>
 */
public final class BallotGenerator {

    private static final String[] REGIONS = {
            "Tirana","Durres","Vlore","Shkoder","Korce","Fier","Elbasan","Berat",
            "Lushnje","Pogradec","Sarande","Lac","Kavaje","Kukes","Gjirokaster",
            "Patos","Kruje","Peshkopi","Bulqize","Permet","Burrel","Cerrik",
            "Tepelene","Librazhd","Lezhe","Mat","Lukove","Devoll","Kolonje","Diber"
    };
    private static final int[] REGION_WEIGHTS = {
            300,150,110,80,60, 50,45,40,35,30,
            28,26,24,22,20, 18,17,16,15,14,
            13,12,11,10,9, 8,7,6,5,4
    };

    private static final String[] CANDIDATES = {
            "ALICE", "BOB", "CHARLIE", "DANA", "ECHO", "FRANK"
    };
    private static final int[] CANDIDATE_CUM = { 400, 700, 850, 950, 985, 1000 };

    private static final int NUM_STATIONS = 5000;

    private static final int[] HOUR_WEIGHTS = {
            0,0,0,0,0,0,0,           // 00-06 polls closed
            8,15,18,                  // 07-09 morning rush
            12,10,9,10,               // 10-13 midday
            11,12,                    // 14-15
            14,16,17,                 // 16-18 evening rush
            15,8,                     // 19-20 closing
            0,0,0                     // 21-23 polls closed
    };

    /* xorshift64 PRNG — reproducible, allocation-free, fast. */
    private static long rngState;

    private BallotGenerator() {}

    public static void generate(Path out, long count, long seed) throws IOException {
        rngState = seed == 0 ? 1 : seed;

        int[] regionCum = cumulative(REGION_WEIGHTS);
        int   regionTot = regionCum[regionCum.length - 1];
        int[] hourCum   = cumulative(HOUR_WEIGHTS);
        int   hourTot   = hourCum[hourCum.length - 1];

        // Each station gets a region by population-weighted draw, so a busier
        // region ends up with proportionally more polling stations.
        int[] stationRegion = new int[NUM_STATIONS];
        for (int i = 0; i < NUM_STATIONS; i++)
            stationRegion[i] = weightedPick(regionCum, regionTot);

        try (BufferedWriter w = Files.newBufferedWriter(out, StandardCharsets.UTF_8)) {
            w.write("station_id,region,candidate,timestamp\n");
            StringBuilder sb = new StringBuilder(96);
            for (long i = 0; i < count; i++) {
                int sIdx   = skewedIndex(NUM_STATIONS, 2);
                int rIdx   = stationRegion[sIdx];
                int cIdx   = weightedPick(CANDIDATE_CUM, 1000);
                int hour   = weightedPick(hourCum, hourTot);
                int minute = (int)(xrand() & 0x3f) % 60;
                int second = (int)(xrand() & 0x3f) % 60;

                sb.setLength(0);
                sb.append('S');
                pad4(sb, sIdx + 1);
                sb.append(',').append(REGIONS[rIdx])
                  .append(',').append(CANDIDATES[cIdx])
                  .append(",2026-05-24T");
                pad2(sb, hour);   sb.append(':');
                pad2(sb, minute); sb.append(':');
                pad2(sb, second); sb.append('\n');
                w.write(sb.toString());
            }
        }
    }

    /* --- helpers ------------------------------------------------------ */

    private static int[] cumulative(int[] w) {
        int[] c = new int[w.length];
        int s = 0;
        for (int i = 0; i < w.length; i++) { s += w[i]; c[i] = s; }
        return c;
    }

    private static int weightedPick(int[] cum, int total) {
        int r = (int)(urand() * total);
        for (int i = 0; i < cum.length; i++)
            if (r < cum[i]) return i;
        return cum.length - 1;
    }

    /** Index into [0, n) biased toward 0 by taking the min of `strength` uniforms. */
    private static int skewedIndex(int n, int strength) {
        double u = urand();
        for (int i = 1; i < strength; i++) {
            double v = urand();
            if (v < u) u = v;
        }
        int idx = (int)(u * n);
        return idx < n ? idx : n - 1;
    }

    private static long xrand() {
        long x = rngState;
        x ^= x << 13;
        x ^= x >>> 7;
        x ^= x << 17;
        rngState = x;
        return x;
    }

    private static double urand() {
        return (xrand() >>> 11) * (1.0 / (1L << 53));
    }

    private static void pad4(StringBuilder sb, int v) {
        if (v < 10)    sb.append("000");
        else if (v < 100)  sb.append("00");
        else if (v < 1000) sb.append('0');
        sb.append(v);
    }
    private static void pad2(StringBuilder sb, int v) {
        if (v < 10) sb.append('0');
        sb.append(v);
    }
}
