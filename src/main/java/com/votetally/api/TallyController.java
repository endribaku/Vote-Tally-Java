package com.votetally.api;

import com.votetally.VoteTallyProperties;
import com.votetally.api.dto.ControlRequest;
import com.votetally.api.dto.TallyResponse;
import com.votetally.domain.ScheduleChunk;
import com.votetally.domain.SyncMode;
import com.votetally.pipeline.PipelineConfig;
import com.votetally.pipeline.PipelineService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST endpoints driving the live dashboard.
 *
 * <ul>
 *   <li>{@code GET  /api/tally}    – current tally + throughput</li>
 *   <li>{@code POST /api/control}  – restart or stop the pipeline with new config</li>
 * </ul>
 */
@RestController
@RequestMapping("/api")
public class TallyController {

    private final PipelineService     pipeline;
    private final VoteTallyProperties props;

    public TallyController(PipelineService pipeline, VoteTallyProperties props) {
        this.pipeline = pipeline;
        this.props    = props;
    }

    @GetMapping("/tally")
    public TallyResponse tally() {
        return TallyResponse.from(pipeline.snapshot());
    }

    @PostMapping("/control")
    public Map<String, Object> control(@RequestBody ControlRequest req) {
        String action = req.action() == null ? "restart" : req.action();

        if ("stop".equalsIgnoreCase(action)) {
            pipeline.stop();
            return Map.of("ok", true, "message", "stopped");
        }

        SyncMode      mode    = SyncMode.parse(req.mode());
        ScheduleChunk sched   = ScheduleChunk.parse(req.schedule());
        int           threads = req.threads()  != null ? req.threads() : props.getDefaultThreads();
        int           rate    = req.rate()     != null ? req.rate()    : props.getDefaultRate();

        if (threads < 1)  threads = 1;
        if (threads > 64) threads = 64;
        if (rate    < 0)  rate    = 0;

        pipeline.stop();
        pipeline.start(new PipelineConfig(
                mode, sched, threads, rate,
                props.getQueueCapacity(),
                props.getBallotFile()));

        return Map.of("ok", true,
                      "message", "restarted",
                      "mode", mode.wire(),
                      "schedule", sched.wire(),
                      "threads", threads,
                      "rate", rate);
    }
}
