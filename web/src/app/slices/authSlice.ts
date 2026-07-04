import { createSlice } from '@reduxjs/toolkit';
import type { PayloadAction } from '@reduxjs/toolkit';

interface AuthState {
  userRole: 'TREASURER' | 'MEMBER' | 'ADMIN' | 'UNKNOWN';
  groupId: string | null;
  token: string | null;
  isAuthenticated: boolean;
}

const initialState: AuthState = {
  userRole: 'UNKNOWN',
  groupId: null,
  token: null,
  isAuthenticated: false,
};

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    setAuth: (state, action: PayloadAction<AuthState>) => {
      state.userRole = action.payload.userRole;
      state.groupId = action.payload.groupId;
      state.token = action.payload.token;
      state.isAuthenticated = action.payload.isAuthenticated;
    },
    logout: (state) => {
      state.userRole = 'UNKNOWN';
      state.groupId = null;
      state.token = null;
      state.isAuthenticated = false;
    },
  },
});

export const { setAuth, logout } = authSlice.actions;
export default authSlice.reducer;
