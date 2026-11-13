import React from 'react';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Legend,
  Filler,
} from 'chart.js';
import { Line } from 'react-chartjs-2';
import { TrendingUp } from 'lucide-react';
import { RealtimeTransferEvent } from '../types';

ChartJS.register(
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  Title,
  Tooltip,
  Legend,
  Filler
);

interface TransactionChartProps {
  events: RealtimeTransferEvent[];
}

export const TransactionChart: React.FC<TransactionChartProps> = ({ events }) => {
  // Aggregate recent events into time intervals or sequential steps
  const recentEvents = [...events].reverse().slice(-12);

  const labels = recentEvents.length > 0
    ? recentEvents.map((_, idx) => `TX #${idx + 1}`)
    : ['T-0', 'T-1', 'T-2', 'T-3', 'T-4', 'T-5'];

  const amounts = recentEvents.length > 0
    ? recentEvents.map((e) => e.amount)
    : [25, 40, 150, 75, 200, 120];

  const data = {
    labels,
    datasets: [
      {
        label: 'Transfer Volume ($)',
        data: amounts,
        borderColor: '#10B981',
        backgroundColor: 'rgba(16, 185, 129, 0.08)',
        fill: true,
        tension: 0.4,
        pointBackgroundColor: '#10B981',
        pointBorderColor: '#0B0F19',
        pointBorderWidth: 2,
        pointRadius: 4,
        pointHoverRadius: 6,
      },
    ],
  };

  const options = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        display: false,
      },
      tooltip: {
        backgroundColor: '#111827',
        borderColor: '#374151',
        borderWidth: 1,
        titleColor: '#F3F4F6',
        bodyColor: '#10B981',
        padding: 10,
        displayColors: false,
        callbacks: {
          label: (context: any) => `Amount: $${context.raw.toFixed(2)}`,
        },
      },
    },
    scales: {
      x: {
        grid: {
          color: 'rgba(255, 255, 255, 0.04)',
        },
        ticks: {
          color: '#6B7280',
          font: {
            size: 10,
            family: 'JetBrains Mono',
          },
        },
      },
      y: {
        grid: {
          color: 'rgba(255, 255, 255, 0.04)',
        },
        ticks: {
          color: '#6B7280',
          font: {
            size: 10,
            family: 'JetBrains Mono',
          },
          callback: (value: any) => `$${value}`,
        },
      },
    },
  };

  return (
    <div className="rounded-2xl bg-[#111827]/80 border border-gray-800 p-6 shadow-xl">
      <div className="flex items-center justify-between pb-4 border-b border-gray-800 mb-4">
        <div className="flex items-center space-x-3">
          <div className="h-10 w-10 rounded-xl bg-cyan-500/10 border border-cyan-500/20 flex items-center justify-center text-cyan-400">
            <TrendingUp className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-base font-bold text-white tracking-tight">
              Real-Time Settlement Velocity
            </h3>
            <p className="text-xs text-gray-400">Throughput volume from live Kafka transactions</p>
          </div>
        </div>
        <span className="text-xs font-mono text-emerald-400 bg-emerald-500/10 px-2.5 py-1 rounded-md border border-emerald-500/20">
          Sub-5ms Latency
        </span>
      </div>

      <div className="h-56 w-full">
        <Line data={data} options={options} />
      </div>
    </div>
  );
};
