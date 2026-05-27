package com.votetally.pipeline;

import com.votetally.domain.ScheduleChunk;
import com.votetally.domain.SyncMode;

import java.nio.file.Path;

/**
 * One immutable bundle of knobs for a pipeline run. The dashboard's POST
 * /api/control body deserializes into this (via the DTO layer).
 */
public record PipelineConfig(
        SyncMode      mode,
        ScheduleChunk schedule,
        int           threads,
        int           ratePerSec,    // 0 = unlimited
        int           queueCapacity, // 0 = default 4096
        Path          ballotFile
) {
    public int effectiveQueueCapacity() {
        return queueCapacity > 0 ? queueCapacity : 4096;
    }
}
