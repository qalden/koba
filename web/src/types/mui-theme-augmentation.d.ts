import type { Theme } from '@mui/material/styles';
import type {} from '@mui/x-data-grid';

declare module '@mui/material/styles' {
  interface Components {
    MuiDataGrid?: {
      styleOverrides?: Record<string, any>;
    };
  }
}
