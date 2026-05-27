import React from 'react';

export default function RegionsTable({ regions }) {
  return (
    <div className="card">
      <h2>Top regions (by turnout)</h2>
      <table className="regions">
        <thead>
          <tr>
            <th>region</th>
            <th className="num">ballots</th>
            <th className="num">%</th>
          </tr>
        </thead>
        <tbody>
          {regions.slice(0, 10).map(r => (
            <tr key={r.name}>
              <td>{r.name}</td>
              <td className="num">{r.count.toLocaleString()}</td>
              <td className="num">{r.pct.toFixed(2)}%</td>
            </tr>
          ))}
          {regions.length === 0 && (
            <tr><td colSpan="3" style={{ color: '#999', padding: '12px 8px' }}>
              waiting for ballots…
            </td></tr>
          )}
        </tbody>
      </table>
    </div>
  );
}
