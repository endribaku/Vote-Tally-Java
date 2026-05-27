package com.votetally.api.dto;

import com.votetally.domain.Stats;
import com.votetally.pipeline.PipelineConfig;
import com.votetally.pipeline.PipelineService;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Wire format for {@code GET /api/tally}. Jackson serializes records by
 * field name with no extra annotations.
 */
public record TallyResponse(
        long             totalBallots,
        long             invalidBallots,
        double           ballotsPerSec,
        String           winner,
        Settings         settings,
        List<NameCount>  candidates,
        List<NameCount>  regions,
        List<NameCount>  stations,
        long[]           hourHist
) {
    public record Settings(
            String  mode,
            String  schedule,
            int     threads,
            int     rate,
            boolean running
    ) {}

    public record NameCount(String name, long count, double pct) {}

    public static TallyResponse from(PipelineService.Snapshot snap) {
        Stats           s   = snap.stats();
        PipelineConfig  c   = snap.config();

        Settings settings = c == null
                ? new Settings("-", "-", 0, 0, false)
                : new Settings(
                        c.mode().wire(),
                        c.schedule() != null ? c.schedule().wire() : "single",
                        c.threads(),
                        c.ratePerSec(),
                        snap.running());

        if (s == null) {
            return new TallyResponse(
                    0, 0, 0.0, null, settings,
                    List.of(), List.of(), List.of(), new long[24]);
        }

        long total = s.getTotal();

        List<NameCount> cands    = toRanked(s.candidatesRanked(0),   total);
        List<NameCount> regions  = toRanked(s.regionsRanked(10),     total);
        List<NameCount> stations = toRanked(s.stationsRanked(10),    total);

        String winner = cands.isEmpty() ? null : cands.get(0).name();

        return new TallyResponse(
                total,
                s.getInvalid(),
                snap.ballotsPerSec(),
                winner,
                settings,
                cands,
                regions,
                stations,
                s.hourHistSnapshot());
    }

    private static List<NameCount> toRanked(List<Stats.Entry> src, long total) {
        return src.stream()
                .map(e -> new NameCount(e.name(), e.count(),
                        total > 0 ? 100.0 * e.count() / total : 0.0))
                .collect(Collectors.toList());
    }
}
