import React, { useEffect, useState } from 'react';
import { getTally } from './api/client';
import ControlsPanel    from './components/ControlsPanel';
import ThroughputCard   from './components/ThroughputCard';
import CandidateChart   from './components/CandidateChart';
import HourChart        from './components/HourChart';
import RegionsTable     from './components/RegionsTable';
import WinnerBanner     from './components/WinnerBanner';

export default function App() {
  const [tally, setTally] = useState(null);
  const [err,   setErr]   = useState('');

  // Poll /api/tally every 500 ms.
  useEffect(() => {
    let alive = true;
    const tick = async () => {
      try {
        const t = await getTally();
        if (alive) {
          setTally(t);
          setErr('');
        }
      } catch (e) {
        if (alive) setErr(e.message);
      }
    };
    tick();
    const id = setInterval(tick, 500);
    return () => { alive = false; clearInterval(id); };
  }, []);

  const running = tally?.settings?.running ?? false;

  return (
    <>
      <header className="app-header">
        <div>
          <h1>Vote Tally — Live Election-Night Dashboard</h1>
          <div className="sub">
            producer / consumer streaming pipeline · Java + Spring Boot + React
          </div>
        </div>
        <span id="status-pill" className={running ? '' : 'stopped'}>
          {running ? 'RUNNING' : 'STOPPED'}
        </span>
      </header>

      <main>
        <ControlsPanel onError={setErr} err={err}
                       currentSettings={tally?.settings} />

        <div className="row">
          <ThroughputCard bps={tally?.ballotsPerSec ?? 0} />
          <div className="card">
            <h2>Total ballots counted</h2>
            <div className="big-number">
              {(tally?.totalBallots ?? 0).toLocaleString()}
            </div>
            <div className="legend">
              invalid lines skipped:&nbsp;
              {(tally?.invalidBallots ?? 0).toLocaleString()}
            </div>
          </div>
          <WinnerBanner candidates={tally?.candidates ?? []}
                        winner={tally?.winner} />
        </div>

        <div className="row2">
          <div className="card">
            <h2>Candidate vote share</h2>
            <div className="chart-wrap">
              <CandidateChart candidates={tally?.candidates ?? []} />
            </div>
          </div>
          <RegionsTable regions={tally?.regions ?? []} />
        </div>

        <div className="row1">
          <div className="card">
            <h2>Turnout by hour</h2>
            <div className="small-chart">
              <HourChart hours={tally?.hourHist ?? new Array(24).fill(0)} />
            </div>
          </div>
        </div>
      </main>
    </>
  );
}
