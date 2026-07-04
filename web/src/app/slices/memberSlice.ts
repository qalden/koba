import { createSlice } from '@reduxjs/toolkit';
import type { PayloadAction } from '@reduxjs/toolkit';

interface MemberState {
  selectedPeriod?: { start: string; end: string };
  myLoanFilter: 'ACTIVE' | 'ALL';
}

const initialState: MemberState = {
  myLoanFilter: 'ACTIVE',
};

const memberSlice = createSlice({
  name: 'member',
  initialState,
  reducers: {
    setSelectedPeriod: (state, action: PayloadAction<{ start: string; end: string }>) => {
      state.selectedPeriod = action.payload;
    },
    setMyLoanFilter: (state, action: PayloadAction<'ACTIVE' | 'ALL'>) => {
      state.myLoanFilter = action.payload;
    },
  },
});

export const { setSelectedPeriod, setMyLoanFilter } = memberSlice.actions;
export default memberSlice.reducer;
