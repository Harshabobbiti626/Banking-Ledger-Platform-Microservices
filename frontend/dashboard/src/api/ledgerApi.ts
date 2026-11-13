import { apiClient } from './client';
import { Account, TransferRequest, TransferResponse, IntegrityVerificationResult, JournalEntry } from '../types';

export const ledgerApi = {
  getAccounts: async (): Promise<Account[]> => {
    const res = await apiClient.get('/api/v1/accounts');
    return res.data.data;
  },

  getAccount: async (id: string): Promise<Account> => {
    const res = await apiClient.get(`/api/v1/accounts/${id}`);
    return res.data.data;
  },

  createAccount: async (data: { accountNumber: string; name: string; accountType: string; currency: string }): Promise<Account> => {
    const res = await apiClient.post('/api/v1/accounts', data);
    return res.data.data;
  },

  executeTransfer: async (payload: TransferRequest): Promise<TransferResponse> => {
    const idempotencyKey = payload.idempotencyKey || crypto.randomUUID();
    const res = await apiClient.post('/api/v1/transfers', payload, {
      headers: {
        'Idempotency-Key': idempotencyKey,
      },
    });
    return res.data.data;
  },

  verifyLedgerIntegrity: async (): Promise<IntegrityVerificationResult> => {
    const res = await apiClient.get('/api/v1/ledger/verify-integrity');
    return res.data.data;
  },

  getJournalByTransferId: async (transferId: string): Promise<JournalEntry> => {
    const res = await apiClient.get(`/api/v1/ledger/journal-entries/${transferId}`);
    return res.data.data;
  },
};
