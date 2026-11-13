import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { ledgerApi } from '../api/ledgerApi';
import { ShieldCheck, ShieldAlert, RefreshCw, Key, Database, CheckCircle2 } from 'lucide-react';

export const AuditIntegrityCard: React.FC = () => {
  const { data, isLoading, refetch, isFetching } = useQuery({
    queryKey: ['ledger-integrity'],
    queryFn: () => ledgerApi.verifyLedgerIntegrity(),
    refetchInterval: 30000, // Background poll every 30s
  });

  return (
    <div className="rounded-2xl bg-[#111827]/80 border border-gray-800 p-6 shadow-xl relative overflow-hidden">
      {/* Background glow */}
      <div className="absolute top-0 right-0 w-64 h-64 bg-emerald-500/5 rounded-full blur-3xl pointer-events-none" />

      <div className="flex flex-col md:flex-row md:items-center justify-between pb-4 border-b border-gray-800 gap-4">
        <div className="flex items-center space-x-3">
          <div className={`h-11 w-11 rounded-xl flex items-center justify-center border ${
            data?.intact
              ? 'bg-emerald-500/10 border-emerald-500/30 text-emerald-400'
              : 'bg-rose-500/10 border-rose-500/30 text-rose-400'
          }`}>
            {data?.intact ? (
              <ShieldCheck className="h-6 w-6" />
            ) : (
              <ShieldAlert className="h-6 w-6" />
            )}
          </div>
          <div>
            <h3 className="text-base font-bold text-white tracking-tight">
              Cryptographic Hash Chain Verifier
            </h3>
            <p className="text-xs text-gray-400 font-mono">
              SHA-256 Merkle-Sequenced Immutable Audit Trail
            </p>
          </div>
        </div>

        <button
          onClick={() => refetch()}
          disabled={isFetching}
          className="flex items-center space-x-2 px-3.5 py-2 rounded-xl bg-gray-900 hover:bg-gray-800 border border-gray-700/80 text-gray-200 text-xs font-semibold self-start md:self-auto transition-all disabled:opacity-50"
        >
          <RefreshCw className={`h-3.5 w-3.5 text-emerald-400 ${isFetching ? 'animate-spin' : ''}`} />
          <span>{isFetching ? 'Recalculating Proof...' : 'Verify Cryptographic State'}</span>
        </button>
      </div>

      {isLoading ? (
        <div className="py-8 text-center text-gray-500 text-xs">
          Computing SHA-256 hash proofs across ledger entries...
        </div>
      ) : (
        <div className="mt-5 grid grid-cols-1 sm:grid-cols-3 gap-4">
          {/* Status Box */}
          <div className="p-4 rounded-xl bg-gray-900/50 border border-gray-800/80">
            <div className="text-[11px] font-semibold text-gray-400 uppercase tracking-wider mb-1 flex items-center space-x-1.5">
              <CheckCircle2 className="h-3.5 w-3.5 text-emerald-400" />
              <span>Chain Integrity</span>
            </div>
            <div className={`text-base font-bold font-mono ${data?.intact ? 'text-emerald-400' : 'text-rose-400'}`}>
              {data?.intact ? '100% TAMPER-PROOF' : 'CORRUPTION DETECTED'}
            </div>
            <div className="text-[10px] text-gray-500 mt-0.5">Zero cryptographic divergence</div>
          </div>

          {/* Total Ledger Entries Verified */}
          <div className="p-4 rounded-xl bg-gray-900/50 border border-gray-800/80">
            <div className="text-[11px] font-semibold text-gray-400 uppercase tracking-wider mb-1 flex items-center space-x-1.5">
              <Database className="h-3.5 w-3.5 text-cyan-400" />
              <span>Entries Verified</span>
            </div>
            <div className="text-xl font-bold font-mono text-white">
              {data?.totalEntriesChecked ?? 0}
            </div>
            <div className="text-[10px] text-gray-500 mt-0.5">Chained sequential records</div>
          </div>

          {/* Latest Root Hash */}
          <div className="p-4 rounded-xl bg-gray-900/50 border border-gray-800/80">
            <div className="text-[11px] font-semibold text-gray-400 uppercase tracking-wider mb-1 flex items-center space-x-1.5">
              <Key className="h-3.5 w-3.5 text-amber-400" />
              <span>Latest Chain Hash</span>
            </div>
            <div className="text-xs font-mono text-gray-300 truncate" title={data?.latestLedgerHash || 'None'}>
              {data?.latestLedgerHash ? `${data.latestLedgerHash.substring(0, 16)}...` : '0000000000000000'}
            </div>
            <div className="text-[10px] text-gray-500 mt-0.5">SHA-256 HMAC-Ready</div>
          </div>
        </div>
      )}
    </div>
  );
};
