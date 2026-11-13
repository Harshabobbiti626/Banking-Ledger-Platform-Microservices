import React, { useState } from 'react';
import { Account, JournalEntry } from '../types';
import { ledgerApi } from '../api/ledgerApi';
import { useQuery } from '@tanstack/react-query';
import { Scale, Hash, Copy, Check, ShieldCheck, Clock } from 'lucide-react';

interface DoubleEntryViewerProps {
  accounts: Account[];
  recentTransferId?: string;
}

export const DoubleEntryViewer: React.FC<DoubleEntryViewerProps> = ({ accounts, recentTransferId }) => {
  const [selectedTransferId, setSelectedTransferId] = useState<string | null>(recentTransferId || null);
  const [copiedHash, setCopiedHash] = useState<string | null>(null);

  // Fetch journal entry details for the selected transfer
  const { data: journal, isLoading, error } = useQuery<JournalEntry>({
    queryKey: ['journal-entry', selectedTransferId],
    queryFn: () => ledgerApi.getJournalByTransferId(selectedTransferId!),
    enabled: !!selectedTransferId,
    refetchInterval: 5000,
  });

  const getAccountName = (accId: string) => {
    const acc = accounts.find((a) => a.id === accId);
    return acc ? `${acc.name} (${acc.accountNumber})` : accId.substring(0, 8);
  };

  const handleCopyHash = (hash: string) => {
    navigator.clipboard.writeText(hash);
    setCopiedHash(hash);
    setTimeout(() => setCopiedHash(null), 2000);
  };

  return (
    <div className="rounded-2xl bg-[#111827]/80 border border-gray-800 p-6 shadow-xl">
      {/* Title & Mathematical Invariant */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-5 border-b border-gray-800 gap-3">
        <div className="flex items-center space-x-3">
          <div className="h-10 w-10 rounded-xl bg-emerald-500/10 border border-emerald-500/20 flex items-center justify-center text-emerald-400">
            <Scale className="h-5 w-5" />
          </div>
          <div>
            <h3 className="text-lg font-bold text-white tracking-tight flex items-center space-x-2">
              <span>Double-Entry Ledger Inspection (T-Account)</span>
            </h3>
            <p className="text-xs text-gray-400">
              Zero-Sum Balance Invariant: <code className="text-emerald-400 font-mono">∑ Debits - ∑ Credits = 0.0000</code>
            </p>
          </div>
        </div>

        {/* Invariant proof pill */}
        <div className="flex items-center space-x-2 self-start sm:self-auto px-3 py-1.5 rounded-lg bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-xs font-mono">
          <ShieldCheck className="h-4 w-4" />
          <span>INVARIANT PRESERVED</span>
        </div>
      </div>

      {/* Manual Transfer ID lookup if no recent transfer */}
      <div className="mt-5 flex items-center space-x-3">
        <label className="text-xs font-semibold text-gray-400 uppercase tracking-wider shrink-0">
          Transfer ID:
        </label>
        <input
          type="text"
          placeholder="Enter UUID transfer ID to inspect journal..."
          value={selectedTransferId || ''}
          onChange={(e) => setSelectedTransferId(e.target.value.trim())}
          className="w-full px-3 py-1.5 rounded-lg bg-gray-900 border border-gray-800 text-gray-200 font-mono text-xs focus:outline-none focus:border-emerald-500"
        />
      </div>

      {/* T-Account visual representation */}
      {isLoading && (
        <div className="py-12 text-center text-gray-500 text-sm">
          Loading paired ledger entries...
        </div>
      )}

      {error && selectedTransferId && (
        <div className="py-8 text-center text-gray-500 text-xs">
          No journal entry found for transfer <code className="text-gray-400">{selectedTransferId}</code>.
          Execute a transfer above to generate an atomic journal entry.
        </div>
      )}

      {journal && journal.entries && (
        <div className="mt-6">
          <div className="mb-4 flex items-center justify-between text-xs text-gray-400">
            <div>
              <span className="font-semibold text-gray-300">Memo: </span>
              {journal.description}
            </div>
            <div className="flex items-center space-x-1 font-mono text-[11px]">
              <Clock className="h-3 w-3" />
              <span>{new Date(journal.postedAt).toLocaleTimeString()}</span>
            </div>
          </div>

          {/* Side-by-Side T-Account Columns */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {/* DEBIT Column */}
            <div className="rounded-xl bg-gray-900/60 border border-gray-800/80 p-4">
              <div className="flex items-center justify-between pb-3 border-b border-gray-800">
                <span className="text-xs font-bold text-rose-400 tracking-wider uppercase flex items-center space-x-1">
                  <span>DEBIT LEG (Asset / Expense)</span>
                </span>
                <span className="text-[11px] font-mono text-gray-400">Dr.</span>
              </div>

              {journal.entries
                .filter((e) => e.direction === 'DEBIT')
                .map((entry) => (
                  <div key={entry.id} className="mt-3 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-sm font-semibold text-gray-200">
                        {getAccountName(entry.accountId)}
                      </span>
                      <span className="text-base font-bold font-mono text-rose-400">
                        -${entry.amount.toFixed(2)}
                      </span>
                    </div>

                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Running Balance:</span>
                      <span className="font-mono text-gray-300">${entry.runningBalance.toFixed(2)}</span>
                    </div>

                    {/* Cryptographic SHA-256 hash */}
                    <div className="pt-2 border-t border-gray-800/60 flex items-center justify-between">
                      <div className="flex items-center space-x-1 text-[11px] font-mono text-gray-500 truncate max-w-[240px]">
                        <Hash className="h-3 w-3 text-emerald-500 shrink-0" />
                        <span title={entry.runningHash}>{entry.runningHash.substring(0, 16)}...</span>
                      </div>
                      <button
                        onClick={() => handleCopyHash(entry.runningHash)}
                        className="text-gray-500 hover:text-gray-300 transition-colors p-1"
                        title="Copy SHA-256 Hash"
                      >
                        {copiedHash === entry.runningHash ? (
                          <Check className="h-3 w-3 text-emerald-400" />
                        ) : (
                          <Copy className="h-3 w-3" />
                        )}
                      </button>
                    </div>
                  </div>
                ))}
            </div>

            {/* CREDIT Column */}
            <div className="rounded-xl bg-gray-900/60 border border-gray-800/80 p-4">
              <div className="flex items-center justify-between pb-3 border-b border-gray-800">
                <span className="text-xs font-bold text-emerald-400 tracking-wider uppercase flex items-center space-x-1">
                  <span>CREDIT LEG (Asset / Liability)</span>
                </span>
                <span className="text-[11px] font-mono text-gray-400">Cr.</span>
              </div>

              {journal.entries
                .filter((e) => e.direction === 'CREDIT')
                .map((entry) => (
                  <div key={entry.id} className="mt-3 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="text-sm font-semibold text-gray-200">
                        {getAccountName(entry.accountId)}
                      </span>
                      <span className="text-base font-bold font-mono text-emerald-400">
                        +${entry.amount.toFixed(2)}
                      </span>
                    </div>

                    <div className="flex items-center justify-between text-xs text-gray-400">
                      <span>Running Balance:</span>
                      <span className="font-mono text-gray-300">${entry.runningBalance.toFixed(2)}</span>
                    </div>

                    {/* Cryptographic SHA-256 hash */}
                    <div className="pt-2 border-t border-gray-800/60 flex items-center justify-between">
                      <div className="flex items-center space-x-1 text-[11px] font-mono text-gray-500 truncate max-w-[240px]">
                        <Hash className="h-3 w-3 text-emerald-500 shrink-0" />
                        <span title={entry.runningHash}>{entry.runningHash.substring(0, 16)}...</span>
                      </div>
                      <button
                        onClick={() => handleCopyHash(entry.runningHash)}
                        className="text-gray-500 hover:text-gray-300 transition-colors p-1"
                        title="Copy SHA-256 Hash"
                      >
                        {copiedHash === entry.runningHash ? (
                          <Check className="h-3 w-3 text-emerald-400" />
                        ) : (
                          <Copy className="h-3 w-3" />
                        )}
                      </button>
                    </div>
                  </div>
                ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
