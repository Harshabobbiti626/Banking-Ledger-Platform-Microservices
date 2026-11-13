import React from 'react';
import { RealtimeTransferEvent } from '../types';
import { Radio, AlertTriangle, CheckCircle, Zap } from 'lucide-react';
import { notificationApi } from '../api/notificationApi';

interface LiveEventFeedProps {
  events: RealtimeTransferEvent[];
  wsConnected: boolean;
}

export const LiveEventFeed: React.FC<LiveEventFeedProps> = ({ events, wsConnected }) => {
  const [isSimulating, setIsSimulating] = React.useState(false);

  const handleSimulate = async () => {
    setIsSimulating(true);
    try {
      await notificationApi.simulateEvent({
        eventId: crypto.randomUUID(),
        transferId: crypto.randomUUID(),
        sourceAccountId: crypto.randomUUID(),
        destinationAccountId: crypto.randomUUID(),
        amount: Math.floor(Math.random() * 500) + 10,
        currency: 'USD',
        status: 'SETTLED',
        timestamp: new Date().toISOString(),
      });
    } catch (err) {
      console.error('Simulation failed:', err);
    } finally {
      setIsSimulating(false);
    }
  };

  return (
    <div className="rounded-2xl bg-[#111827]/80 border border-gray-800 p-6 shadow-xl flex flex-col h-full">
      {/* Header */}
      <div className="flex items-center justify-between pb-4 border-b border-gray-800 mb-4">
        <div className="flex items-center space-x-2.5">
          <div className="h-8 w-8 rounded-lg bg-emerald-500/10 border border-emerald-500/20 flex items-center justify-center text-emerald-400">
            <Radio className="h-4 w-4" />
          </div>
          <div>
            <h3 className="text-sm font-bold text-white tracking-tight">Live Event Stream</h3>
            <div className="flex items-center space-x-1.5 text-[11px] text-gray-400">
              <span className={`inline-block h-2 w-2 rounded-full ${wsConnected ? 'bg-emerald-400 animate-pulse' : 'bg-rose-500'}`} />
              <span>{wsConnected ? 'STOMP Push Active' : 'Disconnected'}</span>
            </div>
          </div>
        </div>

        <button
          onClick={handleSimulate}
          disabled={isSimulating}
          className="flex items-center space-x-1 px-2.5 py-1.5 rounded-lg bg-gray-800 hover:bg-gray-700 text-gray-300 text-xs font-medium border border-gray-700/60 transition-colors disabled:opacity-50"
          title="Push simulated event via backend WebSocket broker"
        >
          <Zap className="h-3 w-3 text-amber-400" />
          <span>Simulate</span>
        </button>
      </div>

      {/* Events List */}
      <div className="space-y-2.5 overflow-y-auto max-h-[420px] pr-1">
        {events.length === 0 ? (
          <div className="py-12 text-center text-gray-500 text-xs space-y-2">
            <Radio className="h-6 w-6 mx-auto text-gray-600 animate-pulse" />
            <p>Awaiting incoming Kafka settlement events...</p>
            <p className="text-[11px] text-gray-600">Execute a transfer above or click Simulate to push an event.</p>
          </div>
        ) : (
          events.map((e) => (
            <div
              key={e.eventId || e.transferId}
              className="p-3 rounded-xl bg-gray-900/60 hover:bg-gray-900 border border-gray-800/80 transition-all text-xs"
            >
              <div className="flex items-center justify-between mb-1.5">
                <span
                  className={`px-2 py-0.5 rounded text-[10px] font-mono font-bold uppercase tracking-wider flex items-center space-x-1 ${
                    e.status === 'SETTLED'
                      ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                      : e.status === 'REJECTED' || e.status === 'FAILED'
                      ? 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                      : 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                  }`}
                >
                  {e.status === 'SETTLED' ? (
                    <CheckCircle className="h-2.5 w-2.5" />
                  ) : (
                    <AlertTriangle className="h-2.5 w-2.5" />
                  )}
                  <span>{e.status}</span>
                </span>
                <span className="text-[10px] text-gray-500 font-mono">
                  {e.timestamp ? new Date(e.timestamp).toLocaleTimeString() : 'Just now'}
                </span>
              </div>

              <div className="flex items-center justify-between">
                <div className="font-mono text-gray-300 font-semibold text-sm">
                  ${e.amount?.toFixed(2)} {e.currency}
                </div>
                <div className="text-[10px] font-mono text-gray-500 truncate max-w-[140px]" title={e.transferId}>
                  TX: {e.transferId?.substring(0, 8)}...
                </div>
              </div>

              {e.failureReason && (
                <div className="mt-1 text-[11px] text-rose-400 truncate">
                  Error: {e.failureReason}
                </div>
              )}
            </div>
          ))
        )}
      </div>
    </div>
  );
};
