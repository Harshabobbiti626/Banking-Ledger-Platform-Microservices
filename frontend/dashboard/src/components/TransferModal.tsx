import React, { useState, useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { RootState } from '../store';
import { setTransferModalOpen } from '../store/ledgerSlice';
import { Account, TransferRequest } from '../types';
import { ledgerApi } from '../api/ledgerApi';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X, RefreshCw, Send, AlertCircle, CheckCircle2, ShieldCheck } from 'lucide-react';

interface TransferModalProps {
  accounts: Account[];
}

export const TransferModal: React.FC<TransferModalProps> = ({ accounts }) => {
  const dispatch = useDispatch();
  const queryClient = useQueryClient();
  const isOpen = useSelector((state: RootState) => state.ledger.isTransferModalOpen);
  const selectedAccountId = useSelector((state: RootState) => state.ledger.selectedAccountId);

  const [sourceAccountId, setSourceAccountId] = useState<string>('');
  const [destinationAccountId, setDestinationAccountId] = useState<string>('');
  const [amount, setAmount] = useState<string>('50.00');
  const [description, setDescription] = useState<string>('Real-time ledger settlement');
  const [idempotencyKey, setIdempotencyKey] = useState<string>(crypto.randomUUID());
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [successInfo, setSuccessInfo] = useState<{ id: string; status: string } | null>(null);

  useEffect(() => {
    if (selectedAccountId) {
      setSourceAccountId(selectedAccountId);
      const other = accounts.find((a) => a.id !== selectedAccountId);
      if (other) {
        setDestinationAccountId(other.id);
      }
    } else if (accounts.length >= 2) {
      setSourceAccountId(accounts[0].id);
      setDestinationAccountId(accounts[1].id);
    }
  }, [selectedAccountId, accounts]);

  const sourceAccount = accounts.find((a) => a.id === sourceAccountId);

  const transferMutation = useMutation({
    mutationFn: (payload: TransferRequest) => ledgerApi.executeTransfer(payload),
    onSuccess: (data) => {
      setSuccessInfo({ id: data.transferId, status: data.status });
      setErrorMsg(null);
      // Invalidate queries to update cards and balances immediately
      queryClient.invalidateQueries({ queryKey: ['accounts'] });
      queryClient.invalidateQueries({ queryKey: ['audit-logs'] });
      queryClient.invalidateQueries({ queryKey: ['ledger-integrity'] });
      // Keep modal open momentarily to show receipt, or regenerate key
      setIdempotencyKey(crypto.randomUUID());
    },
    onError: (err: Error) => {
      setErrorMsg(err.message || 'Transaction failed to commit to ledger');
      setSuccessInfo(null);
    },
  });

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setErrorMsg(null);
    setSuccessInfo(null);

    const numAmount = parseFloat(amount);
    if (isNaN(numAmount) || numAmount <= 0) {
      setErrorMsg('Please specify a positive transfer amount');
      return;
    }

    if (sourceAccountId === destinationAccountId) {
      setErrorMsg('Source and Destination accounts must be distinct');
      return;
    }

    if (sourceAccount && numAmount > sourceAccount.availableBalance) {
      setErrorMsg(`Insufficient available funds (Max: $${sourceAccount.availableBalance.toFixed(2)})`);
      return;
    }

    transferMutation.mutate({
      sourceAccountId,
      destinationAccountId,
      amount: numAmount,
      currency: sourceAccount?.currency || 'USD',
      description,
      idempotencyKey,
    });
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm animate-fadeIn">
      <div className="relative w-full max-w-lg rounded-2xl bg-[#111827] border border-gray-800 shadow-2xl p-6 sm:p-8">
        {/* Header */}
        <div className="flex items-center justify-between pb-5 border-b border-gray-800">
          <div>
            <h2 className="text-xl font-bold text-white tracking-tight flex items-center space-x-2">
              <span>Execute Double-Entry Transfer</span>
            </h2>
            <p className="text-xs text-gray-400 mt-0.5">ACID atomic journal entry across debit and credit legs</p>
          </div>
          <button
            onClick={() => dispatch(setTransferModalOpen(false))}
            className="p-1 rounded-lg text-gray-400 hover:text-white hover:bg-gray-800 transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Feedback alerts */}
        {errorMsg && (
          <div className="mt-4 p-3.5 rounded-xl bg-rose-500/10 border border-rose-500/20 text-rose-400 text-xs flex items-start space-x-2.5">
            <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
            <div>
              <span className="font-semibold">Transaction Rejected: </span>
              {errorMsg}
            </div>
          </div>
        )}

        {successInfo && (
          <div className="mt-4 p-3.5 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-xs flex items-start space-x-2.5">
            <CheckCircle2 className="h-4 w-4 shrink-0 mt-0.5" />
            <div>
              <div className="font-bold">Transaction Successfully Settled!</div>
              <div className="font-mono text-[11px] mt-0.5 text-emerald-300">
                TX ID: {successInfo.id}
              </div>
            </div>
          </div>
        )}

        {/* Transfer Form */}
        <form onSubmit={handleSubmit} className="mt-5 space-y-4">
          {/* Source Account */}
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-1.5">
              Source Account (Debit)
            </label>
            <select
              value={sourceAccountId}
              onChange={(e) => setSourceAccountId(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-gray-900 border border-gray-700 text-gray-200 text-sm focus:outline-none focus:border-emerald-500 transition-colors"
            >
              {accounts.map((acc) => (
                <option key={acc.id} value={acc.id}>
                  {acc.name} ({acc.accountNumber}) — Avail: ${acc.availableBalance.toFixed(2)}
                </option>
              ))}
            </select>
          </div>

          {/* Destination Account */}
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-1.5">
              Destination Account (Credit)
            </label>
            <select
              value={destinationAccountId}
              onChange={(e) => setDestinationAccountId(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-gray-900 border border-gray-700 text-gray-200 text-sm focus:outline-none focus:border-emerald-500 transition-colors"
            >
              {accounts.map((acc) => (
                <option key={acc.id} value={acc.id} disabled={acc.id === sourceAccountId}>
                  {acc.name} ({acc.accountNumber}) — {acc.currency}
                </option>
              ))}
            </select>
          </div>

          {/* Amount & Currency */}
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-1.5">
              Amount (4-Decimal Precision)
            </label>
            <div className="relative">
              <span className="absolute left-3.5 top-2.5 text-gray-500 font-mono text-sm">$</span>
              <input
                type="number"
                step="0.0001"
                min="0.0001"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                placeholder="0.00"
                required
                className="w-full pl-8 pr-4 py-2.5 rounded-xl bg-gray-900 border border-gray-700 text-gray-100 font-mono text-sm focus:outline-none focus:border-emerald-500 transition-colors"
              />
            </div>
          </div>

          {/* Description */}
          <div>
            <label className="block text-xs font-semibold text-gray-300 uppercase tracking-wider mb-1.5">
              Memo / Purpose
            </label>
            <input
              type="text"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              className="w-full px-3.5 py-2.5 rounded-xl bg-gray-900 border border-gray-700 text-gray-200 text-sm focus:outline-none focus:border-emerald-500 transition-colors"
            />
          </div>

          {/* Idempotency Key */}
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <label className="text-xs font-semibold text-gray-400 uppercase tracking-wider flex items-center space-x-1">
                <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                <span>Idempotency-Key (Header)</span>
              </label>
              <button
                type="button"
                onClick={() => setIdempotencyKey(crypto.randomUUID())}
                className="text-[11px] text-emerald-400 hover:text-emerald-300 flex items-center space-x-1"
                title="Generate new UUID key"
              >
                <RefreshCw className="h-3 w-3" />
                <span>Regenerate</span>
              </button>
            </div>
            <input
              type="text"
              value={idempotencyKey}
              onChange={(e) => setIdempotencyKey(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-gray-950 border border-gray-800 text-gray-400 font-mono text-xs focus:outline-none"
            />
          </div>

          {/* Action buttons */}
          <div className="pt-4 flex items-center justify-end space-x-3">
            <button
              type="button"
              onClick={() => dispatch(setTransferModalOpen(false))}
              className="px-4 py-2.5 rounded-xl text-gray-400 hover:text-white hover:bg-gray-800 text-sm font-medium transition-colors"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={transferMutation.isPending}
              className="px-6 py-2.5 rounded-xl bg-gradient-to-r from-emerald-500 to-teal-600 hover:from-emerald-600 hover:to-teal-700 text-white font-semibold text-sm flex items-center space-x-2 shadow-lg shadow-emerald-500/20 disabled:opacity-50 transition-all"
            >
              {transferMutation.isPending ? (
                <>
                  <RefreshCw className="h-4 w-4 animate-spin" />
                  <span>Committing...</span>
                </>
              ) : (
                <>
                  <Send className="h-4 w-4" />
                  <span>Execute Transfer</span>
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
