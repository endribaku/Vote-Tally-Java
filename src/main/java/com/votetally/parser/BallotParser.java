package com.votetally.parser;

import com.votetally.domain.BallotRecord;

/**
 * Parse one CSV ballot line of the form
 * {@code station_id,region,candidate,YYYY-MM-DDTHH:MM:SS}.
 *
 * <p>Only the hour is kept from the timestamp; the rest is discarded.
 * Returns {@code null} for malformed lines — callers count those.
 */
public final class BallotParser {

    private BallotParser() {}

    public static BallotRecord parse(String line) {
        if (line == null || line.isEmpty())
            return null;

        // Split on commas. We expect exactly four fields.
        int c1 = line.indexOf(',');
        if (c1 < 0) return null;
        int c2 = line.indexOf(',', c1 + 1);
        if (c2 < 0) return null;
        int c3 = line.indexOf(',', c2 + 1);
        if (c3 < 0) return null;

        String station   = line.substring(0,      c1).trim();
        String region    = line.substring(c1 + 1, c2).trim();
        String candidate = line.substring(c2 + 1, c3).trim();
        String timestamp = line.substring(c3 + 1).trim();

        if (station.isEmpty() || region.isEmpty() || candidate.isEmpty())
            return null;

        // Hour is the two digits immediately after 'T' in the timestamp.
        int tPos = timestamp.indexOf('T');
        if (tPos < 0 || tPos + 3 > timestamp.length())
            return null;
        char h1 = timestamp.charAt(tPos + 1);
        char h2 = timestamp.charAt(tPos + 2);
        if (!Character.isDigit(h1) || !Character.isDigit(h2))
            return null;
        int hour = (h1 - '0') * 10 + (h2 - '0');
        if (hour < 0 || hour > 23)
            return null;

        return new BallotRecord(station, region, candidate, hour);
    }
}
