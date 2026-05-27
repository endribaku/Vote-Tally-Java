import React from 'react';

export default function WinnerBanner({ candidates, winner }) {
  const top    = candidates[0];
  const second = candidates[1];
  const margin = top && second ? (top.pct - second.pct) : (top?.pct ?? 0);
  const declared = top?.pct >= 50;

  return (
    <div className="card">
      <div className={'winner ' + (declared ? 'declared' : '')}>
        <small>PROVISIONAL WINNER</small>
        {winner || '—'}
      </div>
      <div className="legend">
        {top
          ? `${top.pct.toFixed(2)}%  ·  margin ${margin.toFixed(2)} pp`
          : 'awaiting first ballots'}
      </div>
    </div>
  );
}
