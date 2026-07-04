import { configureStore } from '@reduxjs/toolkit';
import authReducer from './slices/authSlice';
import treasurerReducer from './slices/treasurerSlice';
import memberReducer from './slices/memberSlice';

export const store = configureStore({
  reducer: {
    auth: authReducer,
    treasurer: treasurerReducer,
    member: memberReducer,
  },
});

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
