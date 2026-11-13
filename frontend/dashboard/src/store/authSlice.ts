import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import { UserSession } from '../types';

interface AuthState {
  user: UserSession | null;
  isAuthenticated: boolean;
  isLoading: boolean;
}

const initialToken = localStorage.getItem('apex_token');
const initialUser = localStorage.getItem('apex_user');

const initialState: AuthState = {
  user: initialUser ? JSON.parse(initialUser) : (initialToken ? {
    userId: 'demo-user-id',
    username: 'alice',
    role: 'ROLE_USER',
    token: initialToken,
  } : null),
  isAuthenticated: !!initialToken,
  isLoading: false,
};

export const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setCredentials: (
      state,
      action: PayloadAction<{ user: UserSession }>
    ) => {
      state.user = action.payload.user;
      state.isAuthenticated = true;
      localStorage.setItem('apex_token', action.payload.user.token);
      localStorage.setItem('apex_user', JSON.stringify(action.payload.user));
    },
    logout: (state) => {
      state.user = null;
      state.isAuthenticated = false;
      localStorage.removeItem('apex_token');
      localStorage.removeItem('apex_user');
    },
  },
});

export const { setCredentials, logout } = authSlice.actions;
export default authSlice.reducer;
