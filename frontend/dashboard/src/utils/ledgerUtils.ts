import { LedgerEntry } from '../types';

export const calculateJournalNetBalance = (entries: LedgerEntry[]): number => {
  return entries.reduce((acc, entry) => {
    return entry.direction === 'CREDIT' ? acc + entry.amount : acc - entry.amount;
  }, 0);
};

export const isJournalBalanced = (entries: LedgerEntry[]): boolean => {
  return Math.abs(calculateJournalNetBalance(entries)) < 0.0001;
};

export const formatLedgerAmount = (amount: number, currency: string = 'USD'): string => {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 4,
  }).format(amount);
};

