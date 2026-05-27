import React from 'react';
import { Line } from 'react-chartjs-2';
import {
  Chart as ChartJS,
  CategoryScale, LinearScale, PointElement, LineElement,
  Filler, Tooltip, Legend,
} from 'chart.js';

ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement,
                 Filler, Tooltip, Legend);

const HOUR_LABELS = Array.from({ length: 24 },
  (_, h) => (h < 10 ? '0' + h : '' + h) + ':00');

export default function HourChart({ hours }) {
  const data = {
    labels: HOUR_LABELS,
    datasets: [{
      label: 'ballots',
      data: hours,
      borderColor: '#1a3a6e',
      backgroundColor: 'rgba(26, 58, 110, 0.15)',
      fill: true,
      tension: 0.25,
      pointRadius: 0,
    }],
  };
  const options = {
    responsive: true,
    maintainAspectRatio: false,
    animation: { duration: 250 },
    plugins: { legend: { display: false } },
    scales: { y: { beginAtZero: true } },
  };
  return <Line data={data} options={options} />;
}
