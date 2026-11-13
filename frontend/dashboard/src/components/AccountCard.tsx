import React from 'react';
import { Account } from '../types';
import { ArrowUpRight, Copy, Check, Lock, Wallet, Landmark } from 'lucide-react';
import { useDispatch } from 'react-redux';
import { setSelectedAccount, setTransferModalOpen } from '../store/ledgerSlice';

interface AccountCardProps {
  account: Account;
  isSelected?: boolean;
}

export const AccountCard: React.FC<AccountCardProps> = ({ account, isSelected }) => {
  const dispatch = useDispatch();
  const [copied, setCopied] = React.useState(false);

  const handleCopy = (e: React.MouseEvent) => {
    e.stopPropagation();
    navigator.clipboard.writeText(account.id);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  const handleInitiateTransfer = (e: React.MouseEvent) => {
    e.stopPropagation();
    dispatch(setSelectedAccount(account.id));
    dispatch(setTransferModalOpen(true));
  };

  const formatCurrency = (val: number, cur: string) => {
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: cur || 'USD',
      minimumFractionDigits: 2,
      maximumFractionDigits: 4,
    }).format(val);
  };

  return (
    <div
      onClick={() => dispatch(setSelectedAccount(account.id))}
      className={`group relative overflow-hidden rounded-2xl p-6 transition-all duration-300 cursor-pointer border ${
        isSelected
          ? 'bg-gradient-to-b from-gray-900 to-[#121926] border-emerald-500/50 shadow-xl shadow-emerald-500/10 ring-1 ring-emerald-500/30'
          : 'bg-[#111827]/70 hover:bg-[#111827] border-gray-800/80 hover:border-gray-700 shadow-md'
      }`}
    >
      {/* Decorative gradient glow */}
      <div className="absolute -right-10 -top-10 h-32 w-32 rounded-full bg-emerald-500/5 blur-2xl group-hover:bg-emerald-500/10 transition-colors pointer-events-none" />

      {/* Header */}
      <div className="flex items-start justify-between mb-4">
        <div className="flex items-center space-x-3">
          <div className="h-10 w-10 rounded-xl bg-gray-800 border border-gray-700/60 flex items-center justify-center text-emerald-400 group-hover:scale-105 transition-transform">
            {account.accountType === 'ASSET' ? (
              <Wallet className="h-5 w-5" />
            ) : (
              <Landmark className="h-5 w-5 text-cyan-400" />
            )}
          </div>
          <div>
            <h3 className="font-bold text-gray-100 text-base tracking-tight">{account.name}</h3>
            <div className="flex items-center space-x-2 mt-0.5">
              <span className="text-xs font-mono text-gray-400">{account.accountNumber}</span>
              <button
                onClick={handleCopy}
                className="text-gray-500 hover:text-gray-300 transition-colors"
                title="Copy Account ID"
              >
                {copied ? <Check className="h-3 w-3 text-emerald-400" /> : <Copy className="h-3 w-3" />}
              </button>
            </div>
          </div>
        </div>

        <span
          className={`px-2.5 py-1 text-[11px] font-semibold uppercase tracking-wider rounded-full border ${
            account.accountType === 'ASSET'
              ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/20'
              : 'bg-cyan-500/10 text-cyan-400 border-cyan-500/20'
          }`}
        >
          {account.accountType}
        </span>
      </div>

      {/* Balance Display */}
      <div className="space-y-1 mb-5">
        <div className="text-xs font-medium text-gray-400 uppercase tracking-wider">Available Balance</div>
        <div className="text-2xl lg:text-3xl font-extrabold text-white tracking-tight font-mono">
          {formatCurrency(account.availableBalance, account.currency)}
        </div>
      </div>

      {/* Reserved Balance & Sub-metrics */}
      <div className="pt-4 border-t border-gray-800/80 flex items-center justify-between">
        <div className="flex items-center space-x-1.5 text-xs text-gray-400">
          <Lock className="h-3.5 w-3.5 text-amber-400/80" />
          <span>Reserved:</span>
          <span className="font-mono text-gray-300 font-medium">
            {formatCurrency(account.reservedBalance, account.currency)}
          </span>
        </div>

        <button
          onClick={handleInitiateTransfer}
          className="flex items-center space-x-1 text-xs font-semibold text-emerald-400 hover:text-emerald-300 group-hover:translate-x-0.5 transition-transform"
        >
          <span>Transfer</span>
          <ArrowUpRight className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
};
