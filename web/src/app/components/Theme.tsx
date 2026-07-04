import { ThemeProvider } from '@mui/material/styles';
import CssBaseline from '@mui/material/CssBaseline';
import type { ReactNode } from 'react';
import { kobaTheme } from './theme';

export const KobaThemeProvider = ({ children }: { children: ReactNode }) => (
  <ThemeProvider theme={kobaTheme}>
    <CssBaseline />
    {children}
  </ThemeProvider>
);
