// A thin React wrapper around Chart.js (no extra React-chart library needed).
// Chart.js draws on a <canvas>; we create the chart after the first render and
// destroy it when the data changes or the component disappears.
import { useEffect, useRef } from 'react';
import {
  BarController,
  BarElement,
  CategoryScale,
  Chart,
  Legend,
  LinearScale,
  Tooltip,
} from 'chart.js';

// Register only the parts we use (keeps the bundle small).
Chart.register(BarController, BarElement, CategoryScale, LinearScale, Tooltip, Legend);

export default function ChartCanvas({ type = 'bar', data, options, height = 260, label }) {
  const canvasRef = useRef(null);

  useEffect(() => {
    const chart = new Chart(canvasRef.current, {
      type,
      data,
      options: { responsive: true, maintainAspectRatio: false, ...options },
    });
    return () => chart.destroy();
  }, [type, data, options]);

  return (
    <div style={{ position: 'relative', height }}>
      <canvas ref={canvasRef} role="img" aria-label={label} />
    </div>
  );
}
