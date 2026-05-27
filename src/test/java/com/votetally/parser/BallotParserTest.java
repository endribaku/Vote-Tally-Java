package com.votetally.parser;

import com.votetally.domain.BallotRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BallotParserTest {

    @Test
    void parsesAValidLine() {
        BallotRecord r = BallotParser.parse(
                "S0042,Tirana,ALICE,2026-05-24T08:13:47");
        assertNotNull(r);
        assertEquals("S0042",  r.station());
        assertEquals("Tirana", r.region());
        assertEquals("ALICE",  r.candidate());
        assertEquals(8,        r.hour());
    }

    @Test
    void parsesHour23() {
        BallotRecord r = BallotParser.parse(
                "S1,X,BOB,2026-05-24T23:00:00");
        assertEquals(23, r.hour());
    }

    @Test
    void rejectsHeader() {
        assertNull(BallotParser.parse(
                "station_id,region,candidate,timestamp"));
    }

    @Test
    void rejectsTooFewFields() {
        assertNull(BallotParser.parse("S1,Tirana,ALICE"));
        assertNull(BallotParser.parse("not a valid line"));
        assertNull(BallotParser.parse(""));
        assertNull(BallotParser.parse(null));
    }

    @Test
    void rejectsBadTimestamp() {
        assertNull(BallotParser.parse("S1,Tirana,ALICE,2026-05-24 08:13:47"));
        assertNull(BallotParser.parse("S1,Tirana,ALICE,Txx:00:00"));
    }

    @Test
    void rejectsHourOutOfRange() {
        // The parser only checks "two digits", which 24/99 satisfy. Then
        // the range guard rejects them.
        assertNull(BallotParser.parse("S1,Tirana,ALICE,2026-05-24T24:00:00"));
        assertNull(BallotParser.parse("S1,Tirana,ALICE,2026-05-24T99:00:00"));
    }
}
