import React, { useEffect, useState } from 'react';
import { postControl } from '../api/client';

export default function ControlsPanel({ onError, err, currentSettings }) {
  const [mode,     setMode]     = useState('threadlocal');
  const [schedule, setSchedule] = useState('batch');
  const [threads,  setThreads]  = useState(6);
  const [rate,     setRate]     = useState(0);
  const [busy,     setBusy]     = useState(false);

  // Mirror the server's current settings into the dropdowns so the UI
  // reflects whatever is actually running.
  useEffect(() => {
    if (!currentSettings) return;
    setMode(currentSettings.mode || 'threadlocal');
    setSchedule(currentSettings.schedule || 'batch');
    setThreads(currentSettings.threads || 6);
    setRate(currentSettings.rate || 0);
  }, [currentSettings?.mode, currentSettings?.schedule,
      currentSettings?.threads, currentSettings?.rate]);

  const apply = async () => {
    setBusy(true);
    try {
      await postControl({ action: 'restart', mode, schedule, threads, rate });
      onError('');
    } catch (e) {
      onError(e.message);
    } finally {
      setBusy(false);
    }
  };

  const stop = async () => {
    setBusy(true);
    try {
      await postControl({ action: 'stop' });
      onError('');
    } catch (e) {
      onError(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="controls">
      <div className="control">
        <label>Sync strategy</label>
        <select value={mode} onChange={e => setMode(e.target.value)}>
          <option value="threadlocal">threadlocal</option>
          <option value="atomic">atomic</option>
          <option value="synchronized">synchronized</option>
          <option value="lock">lock</option>
        </select>
      </div>
      <div className="control">
        <label>Loop schedule</label>
        <select value={schedule} onChange={e => setSchedule(e.target.value)}>
          <option value="single">single (chunk = 1)</option>
          <option value="batch">batch (chunk = 100)</option>
          <option value="bulk">bulk (chunk = 1000)</option>
        </select>
      </div>
      <div className="control">
        <label>Worker threads</label>
        <select value={threads}
                onChange={e => setThreads(parseInt(e.target.value, 10))}>
          {[1, 2, 4, 6, 8, 10, 12].map(n =>
            <option key={n} value={n}>{n}</option>
          )}
        </select>
      </div>
      <div className="control">
        <label>Producer rate</label>
        <input type="range" min="0" max="1000000" step="1000"
               value={rate}
               onChange={e => setRate(parseInt(e.target.value, 10))} />
        <div className="rate-readout">
          {rate === 0 ? 'no limit' : `${rate.toLocaleString()} / sec`}
        </div>
      </div>
      <div className="control">
        <button onClick={apply} disabled={busy}>Apply &amp; restart</button>
      </div>
      <div className="control">
        <button className="stop" onClick={stop} disabled={busy}>Stop</button>
      </div>
      <div className="control" style={{ flex: 1, alignItems: 'flex-end' }}>
        <span className="err">{err}</span>
      </div>
    </div>
  );
}
