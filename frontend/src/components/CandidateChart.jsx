import React from 'react';
import { Bar } from 'react-chartjs-2';
import {
  Chart as ChartJS,
  CategoryScale, LinearScale, BarElement,
  Tooltip, Legend,
} from 'chart.js';

ChartJS.register(CategoryScale, LinearScale, BarElement, Tooltip, Legend);

export default function CandidateChart({ candidates }) {
  const data = {
    labels: candidates.map(c => c.name),
    datasets: [{
      label: 'votes',
      data:  candidates.map(c => c.count),
      backgroundColor: candidates.map((_, i) =>
        i === 0 ? '#2e7d32' : '#1a3a6e'),
    }],
  };
  const options = {
    responsive: true,
    maintainAspectRatio: false,
    animation: { duration: 250 },
    plugins: { legend: { display: false } },
    scales: {
      x: { grid: { display: false } },
      y: { beginAtZero: true, ticks: { precision: 0 } },
    },
  };
  return <Bar data={data} options={options} />;
}
