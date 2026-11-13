import { createSlice, PayloadAction } from '@reduxjs/toolkit';
import { RealtimeTransferEvent } from '../types';

interface LedgerState {
  selectedAccountId: string | null;
  isTransferModalOpen: boolean;
  isIntegrityModalOpen: boolean;
  liveEvents: RealtimeTransferEvent[];
  wsConnected: boolean;
}

const initialState: LedgerState = {
  selectedAccountId: null,
  isTransferModalOpen: false,
  isIntegrityModalOpen: false,
  liveEvents: [],
  wsConnected: false,
};

export const ledgerSlice = createSlice({
  name: 'ledger',
  initialState,
  reducers: {
    setSelectedAccount: (state, action: PayloadAction<string | null>) => {
      state.selectedAccountId = action.payload;
    },
    setTransferModalOpen: (state, action: PayloadAction<boolean>) => {
      state.isTransferModalOpen = action.payload;
    },
    setIntegrityModalOpen: (state, action: PayloadAction<boolean>) => {
      state.isIntegrityModalOpen = action.payload;
    },
    addLiveEvent: (state, action: PayloadAction<RealtimeTransferEvent>) => {
      // Keep most recent 50 events in buffer
      state.liveEvents = [action.payload, ...state.liveEvents.slice(0, 49)];
    },
    setWsConnected: (state, action: PayloadAction<boolean>) => {
      state.wsConnected = action.payload;
    },
  },
});

export const {
  setSelectedAccount,
  setTransferModalOpen,
  setIntegrityModalOpen,
  addLiveEvent,
  setWsConnected,
} = ledgerSlice.actions;

export default ledgerSlice.reducer;
