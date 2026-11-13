import { apiClient } from './client';

export interface AuthResponse {
  token: string;
  userId: string;
  username: string;
  role: string;
  expiresIn: number;
}

export const authApi = {
  login: async (username: string, password: string):Promise<AuthResponse> => {
    const res = await apiClient.post('/api/v1/auth/login', { username, password });
    return res.data.data;
  },
  register: async (username: string, email: string, password: string): Promise<AuthResponse> => {
    const res = await apiClient.post('/api/v1/auth/register', { username, email, password });
    return res.data.data;
  },
};
