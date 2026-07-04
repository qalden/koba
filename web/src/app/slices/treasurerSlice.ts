import { createSlice } from '@reduxjs/toolkit';
import type { PayloadAction } from '@reduxjs/toolkit';

interface TreasurerState {
  reconciliationId: string | null;
  reconciliationStatus: 'IDLE' | 'PARSING' | 'MATCHING' | 'VARIANCE_RESOLUTION' | 'AUDIT_LOG';
  progress: number;
  selectedFilters: {
    dateRange?: { start: string; end: string };
    memberId?: string;
  };
}

const initialState: TreasurerState = {
  reconciliationId: null,
  reconciliationStatus: 'IDLE',
  progress: 0,
  selectedFilters: {},
};

const treasurerSlice = createSlice({
  name: 'treasurer',
  initialState,
  reducers: {
    setReconciliationId: (state, action: PayloadAction<string>) => {
      state.reconciliationId = action.payload;
    },
    setReconciliationStatus: (state, action: PayloadAction<TreasurerState['reconciliationStatus']>) => {
      state.reconciliationStatus = action.payload;
    },
    setProgress: (state, action: PayloadAction<number>) => {
      state.progress = action.payload;
    },
    setFilters: (state, action: PayloadAction<TreasurerState['selectedFilters']>) => {
      state.selectedFilters = action.payload;
    },
  },
});

export const { setReconciliationId, setReconciliationStatus, setProgress, setFilters } = treasurerSlice.actions;
export default treasurerSlice.reducer;
