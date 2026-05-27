import React from 'react';

function bucketClass(bps) {
  if (bps >= 100000) return 'high';
  if (bps >= 5000)   return 'mid';
  return 'low';
}

export default function ThroughputCard({ bps }) {
  return (
    <div className="card throughput">
      <h2>Throughput</h2>
      <div className={`big-number ${bucketClass(bps)}`}>
        {Math.round(bps).toLocaleString()}
        <small>ballots / sec</small>
      </div>
      <div className="legend">
        switch the sync dropdown to <code>synchronized</code> and watch
        this number collapse
      </div>
    </div>
  );
}
