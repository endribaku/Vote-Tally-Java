# Vote Tally — Java + Spring Boot + React

A multithreaded vote tally aggregator with a live election-night
dashboard. The backend is Java 17 + Spring Boot. The dashboard is React
+ Vite + Chart.js. The two communicate over a small REST API.

The headline interactive demo: pick a synchronization strategy from a
dropdown, watch the throughput number collapse or recover in real time.

## What's inside

- **Producer–consumer streaming pipeline.** A dedicated reader thread
  pushes ballots into a bounded `ArrayBlockingQueue`; a pool of worker
  threads consumes and tallies.
- **Four sync strategies**, mapping onto OpenMP §5.8:
  - `threadlocal` — each worker has a private `Stats`, merged periodically
    (the lock-free baseline).
  - `atomic` — shared `Stats` updated with `AtomicLong` +
    `ConcurrentHashMap.merge`.
  - `synchronized` — shared `Stats`, each update inside a `synchronized`
    block (equivalent to OpenMP `#pragma omp critical`).
  - `lock` — shared `Stats`, each update inside `ReentrantLock`
    (equivalent to `omp_lock_t`).
- **Loop schedule** as a chunk-size selector — `single` (1),
  `batch` (100), `bulk` (1000) — controls how many ballots a worker
  bulk-pops from the queue per round.

## Project layout

```
Vote Tally Java/
├── pom.xml
├── data/                                   ballot CSV files
│   ├── sample.csv
│   └── big.csv                             (~2M synthetic ballots)
├── src/
│   ├── main/java/com/votetally/            backend
│   │   ├── VoteTallyApplication.java
│   │   ├── domain/   (Stats, SyncMode, ScheduleChunk, BallotRecord, …)
│   │   ├── parser/   BallotParser
│   │   ├── datagen/  BallotGenerator
│   │   ├── pipeline/ PipelineService, BallotProducer, workers/*
│   │   └── api/      TallyController, dto/*
│   ├── main/resources/application.properties
│   └── test/java/com/votetally/parser/BallotParserTest.java
└── frontend/                               React + Vite
    ├── package.json
    ├── vite.config.js
    ├── index.html
    └── src/
        ├── App.jsx
        ├── api/client.js
        └── components/
            ├── ControlsPanel.jsx
            ├── ThroughputCard.jsx
            ├── CandidateChart.jsx
            ├── HourChart.jsx
            ├── RegionsTable.jsx
            └── WinnerBanner.jsx
```

## Prerequisites

- Java 17+ (tested on Corretto 22)
- Maven 3.9+
- Node.js 18+ and npm

## Running (dev mode — two terminals)

**Terminal 1 — backend (Spring Boot on :8080):**

```sh
cd "Vote Tally Java"
mvn spring-boot:run \
  -Dspring-boot.run.arguments="--votetally.ballot-file=data/big.csv \
                               --votetally.default-rate=50000"
```

You should see `Started VoteTallyApplication` and `Default pipeline
started`. The `--votetally.default-rate` flag throttles the producer
so the demo runs for a while instead of finishing in a flash.

**Terminal 2 — frontend (Vite on :5173):**

```sh
cd "Vote Tally Java/frontend"
npm install      # first time only
npm run dev
```

Then open **<http://localhost:5173>** in a browser. Vite proxies
`/api/*` requests to the backend on :8080.

## Using the dashboard

- **Sync strategy / Schedule / Threads / Rate** dropdowns + slider →
  set the new config. Click **Apply & restart** to swap the running
  pipeline. The tally resets to zero, the throughput meter shows the
  new mode's actual ballots/sec.
- **Throughput card** colour-codes the number — green / orange / red
  depending on speed. Switch to `synchronized` and watch it drop.

## Generating ballot files

```sh
java -jar target/votetally-0.1.0.jar generate 5000000 data/huge.csv
# or, without packaging:
mvn -q exec:java -Dexec.mainClass="com.votetally.VoteTallyApplication" \
  -Dexec.args="generate 5000000 data/huge.csv"
```

## REST API summary

| Endpoint | Returns |
|---|---|
| `GET /api/tally` | Current snapshot — totals, candidates, regions, stations, hour histogram, throughput, current settings. |
| `POST /api/control` | Body: `{action, mode, schedule, threads, rate}`. Restarts the pipeline with the new config (`action: "stop"` just stops). |

## Concurrency primitives, mapped to course concepts

| OpenMP / textbook concept | Java equivalent used here |
|---|---|
| Producer-consumer bounded queue (§5.8) | `java.util.concurrent.ArrayBlockingQueue` |
| Worker thread team | one `Thread` per worker, started by `PipelineService` |
| `#pragma omp atomic` | `AtomicLong`, `AtomicLongArray`, `ConcurrentHashMap.merge` |
| `#pragma omp critical` | `synchronized (monitor) { … }` |
| `omp_lock_t` | `java.util.concurrent.locks.ReentrantLock` |
| Threadlocal + reduction | per-thread `LocalStats` + periodic merge into shared `Stats` |

## Tests

```sh
mvn test    # runs the parser unit tests
```
