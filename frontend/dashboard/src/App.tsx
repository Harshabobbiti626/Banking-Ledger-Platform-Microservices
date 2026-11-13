import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { useSelector, useDispatch } from 'react-redux';
import { RootState } from './store';
import { ledgerApi } from './api/ledgerApi';
import { setTransferModalOpen } from './store/ledgerSlice';
import { useTransactionWebSocket } from './hooks/useTransactionWebSocket';
import { Navbar } from './components/Navbar';
import { AccountCard } from './components/AccountCard';
import { TransferModal } from './components/TransferModal';
import { DoubleEntryViewer } from './components/DoubleEntryViewer';
import { AuditIntegrityCard } from './components/AuditIntegrityCard';
import { TransactionChart } from './components/TransactionChart';
import { LiveEventFeed } from './components/LiveEventFeed';
import { PlusCircle, Wallet, Layers, ShieldCheck, Activity } from 'lucide-react';

export const App: React.FC = () => {
  const dispatch = useDispatch();
  const { wsConnected, liveEvents, selectedAccountId } = useSelector((state: RootState) => state.ledger);

  // Initialize background WebSocket subscription
  useTransactionWebSocket();

  // Fetch all accounts
  const { data: accounts = [], isLoading: isLoadingAccounts } = useQuery({
    queryKey: ['accounts'],
    queryFn: () => ledgerApi.getAccounts(),
    refetchInterval: 10000,
  });

  const totalLiquidity = accounts.reduce((acc, curr) => acc + (curr.balance || 0), 0);
  const totalReserved = accounts.reduce((acc, curr) => acc + (curr.reservedBalance || 0), 0);
  const latestTransferId = liveEvents.length > 0 ? liveEvents[0].transferId : undefined;

  return (
    <div className="min-h-screen bg-[#0B0F19] text-gray-100 flex flex-col font-sans">
      <Navbar />

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
        {/* Top Platform KPI Bar */}
        <section className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
          {/* Total System Liquidity */}
          <div className="p-5 rounded-2xl bg-[#111827]/80 border border-gray-800 shadow-lg">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-gray-400 uppercase tracking-wider">
                Total System Liquidity
              </span>
              <Wallet className="h-4 w-4 text-emerald-400" />
            </div>
            <div className="mt-2 text-2xl font-black text-white font-mono">
              ${totalLiquidity.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
            <div className="text-[11px] text-emerald-400/80 mt-1 flex items-center space-x-1">
              <span>Zero fractional reserve deficit</span>
            </div>
          </div>

          {/* Reserved Balances */}
          <div className="p-5 rounded-2xl bg-[#111827]/80 border border-gray-800 shadow-lg">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-gray-400 uppercase tracking-wider">
                Reserved / In-Flight
              </span>
              <Layers className="h-4 w-4 text-amber-400" />
            </div>
            <div className="mt-2 text-2xl font-black text-white font-mono">
              ${totalReserved.toLocaleString('en-US', { minimumFractionDigits: 2 })}
            </div>
            <div className="text-[11px] text-gray-400 mt-1">Pending settlement locks</div>
          </div>

          {/* Active Ledger Accounts */}
          <div className="p-5 rounded-2xl bg-[#111827]/80 border border-gray-800 shadow-lg">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-gray-400 uppercase tracking-wider">
                Live Chart of Accounts
              </span>
              <Activity className="h-4 w-4 text-cyan-400" />
            </div>
            <div className="mt-2 text-2xl font-black text-white font-mono">
              {accounts.length} Accounts
            </div>
            <div className="text-[11px] text-cyan-400/80 mt-1">Asset & Liability segregation</div>
          </div>

          {/* Cryptographic Assurance */}
          <div className="p-5 rounded-2xl bg-[#111827]/80 border border-gray-800 shadow-lg">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-gray-400 uppercase tracking-wider">
                Cryptographic Integrity
              </span>
              <ShieldCheck className="h-4 w-4 text-emerald-400" />
            </div>
            <div className="mt-2 text-2xl font-black text-emerald-400 font-mono">
              SHA-256
            </div>
            <div className="text-[11px] text-gray-400 mt-1">Tamper-evident Merkle sequence</div>
          </div>
        </section>

        {/* Accounts Showcase Section */}
        <section className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-xl font-bold text-white tracking-tight">Active Financial Accounts</h2>
              <p className="text-xs text-gray-400">Select an account to isolate ledger stream or initiate settlements</p>
            </div>
            <button
              onClick={() => dispatch(setTransferModalOpen(true))}
              className="flex items-center space-x-2 px-4 py-2 rounded-xl bg-gradient-to-r from-emerald-500 to-teal-600 hover:from-emerald-600 hover:to-teal-700 text-white font-semibold text-xs shadow-lg shadow-emerald-500/20 transition-all"
            >
              <PlusCircle className="h-4 w-4" />
              <span>New Double-Entry Transfer</span>
            </button>
          </div>

          {isLoadingAccounts ? (
            <div className="py-12 text-center text-gray-500 text-sm">
              Loading ledger accounts from PostgreSQL...
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
              {accounts.map((acc) => (
                <AccountCard
                  key={acc.id}
                  account={acc}
                  isSelected={acc.id === selectedAccountId}
                />
              ))}
            </div>
          )}
        </section>

        {/* Central Dashboard: Double-Entry Viewer & Live Feed */}
        <section className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="lg:col-span-2 space-y-6">
            {/* Double-Entry T-Account Viewer */}
            <DoubleEntryViewer accounts={accounts} recentTransferId={latestTransferId} />

            {/* Velocity & Volume Chart */}
            <TransactionChart events={liveEvents} />

            {/* Cryptographic Hash Chain Audit Card */}
            <AuditIntegrityCard />
          </div>

          <div className="lg:col-span-1">
            {/* Live STOMP Event Feed */}
            <LiveEventFeed events={liveEvents} wsConnected={wsConnected} />
          </div>
        </section>
      </main>

      {/* Transfer Execution Modal */}
      <TransferModal accounts={accounts} />

      {/* Footer */}
      <footer className="border-t border-gray-800 bg-[#0B0F19] py-6 px-6 text-center text-xs text-gray-500 font-mono">
        ApexLedger Architecture © 2026. Enterprise Financial High-Throughput Engine. Built with Spring Boot 3, Kafka, Redis, PostgreSQL, and React.
      </footer>
    </div>
  );
};

export default App;
