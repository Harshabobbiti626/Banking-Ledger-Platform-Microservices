import { apiClient } from './client';
import { AuditLog } from '../types';

export const notificationApi = {
  getAuditLogs: async (): Promise<AuditLog[]> => {
    const res = await apiClient.get('/api/v1/notifications/audit-logs');
    return res.data.data;
  },

  simulateEvent: async (eventPayload: Record<string, unknown>): Promise<void> => {
    await apiClient.post('/api/v1/notifications/simulate-event', eventPayload);
  },
};
