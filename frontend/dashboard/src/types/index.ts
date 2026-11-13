export type AccountType = 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE';

export type EntryDirection = 'DEBIT' | 'CREDIT';

export type TransferStatus = 'PENDING' | 'SETTLED' | 'REJECTED' | 'FAILED';

export interface Account {
  id: string;
  accountNumber: string;
  name: string;
  accountType: AccountType;
  currency: string;
  balance: number;
  reservedBalance: number;
  availableBalance: number;
  version: number;
}

export interface LedgerEntry {
  id: string;
  accountId: string;
  direction: EntryDirection;
  amount: number;
  runningBalance: number;
  runningHash: string;
  timestamp: string;
}

export interface JournalEntry {
  id: string;
  transferId: string;
  description: string;
  postedAt: string;
  entries: LedgerEntry[];
}

export interface TransferRequest {
  sourceAccountId: string;
  destinationAccountId: string;
  amount: number;
  currency: string;
  description: string;
  idempotencyKey?: string;
}

export interface TransferResponse {
  transferId: string;
  status: TransferStatus;
  sourceAccountId: string;
  destinationAccountId: string;
  amount: number;
  currency: string;
  createdAt: string;
  settledAt?: string;
  rejectionReason?: string;
}

export interface IntegrityVerificationResult {
  intact: boolean;
  totalEntriesChecked: number;
  failureReason?: string;
  latestLedgerHash?: string;
  verifiedAt: string;
}

export interface AuditLog {
  id: string;
  eventId: string;
  eventType: string;
  aggregateId: string;
  payload: string;
  createdAt: string;
}

export interface RealtimeTransferEvent {
  eventId: string;
  transferId: string;
  sourceAccountId: string;
  destinationAccountId: string;
  amount: number;
  currency: string;
  status: TransferStatus;
  failureReason?: string;
  timestamp: string;
}

export interface UserSession {
  userId: string;
  username: string;
  role: string;
  token: string;
}
