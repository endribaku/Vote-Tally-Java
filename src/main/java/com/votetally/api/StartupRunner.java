package com.votetally.api;

import com.votetally.VoteTallyProperties;
import com.votetally.domain.ScheduleChunk;
import com.votetally.domain.SyncMode;
import com.votetally.pipeline.PipelineConfig;
import com.votetally.pipeline.PipelineService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Spins up a default pipeline as soon as Spring is ready, so the
 * dashboard has live data the moment a browser connects.
 */
@Component
public class StartupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupRunner.class);

    private final PipelineService     pipeline;
    private final VoteTallyProperties props;

    public StartupRunner(PipelineService pipeline, VoteTallyProperties props) {
        this.pipeline = pipeline;
        this.props    = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        PipelineConfig cfg = new PipelineConfig(
                SyncMode.THREADLOCAL,
                ScheduleChunk.BATCH,
                props.getDefaultThreads(),
                props.getDefaultRate(),
                props.getQueueCapacity(),
                props.getBallotFile()
        );
        pipeline.start(cfg);
        log.info("Default pipeline started: threadlocal/batch, {} threads, " +
                 "file = {}", cfg.threads(), cfg.ballotFile());
        log.info("Dashboard endpoints ready at http://localhost:8080/api/tally");
        log.info("React dev server (run separately): cd frontend && npm run dev");
    }
}
