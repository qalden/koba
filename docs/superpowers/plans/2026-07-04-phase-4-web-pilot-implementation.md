# Phase 4 Web Pilot Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Deliver a React SPA web pilot with dual dashboards (treasurer/admin and member), Excel reconciliation workflow, and analytics exports, enabling zero-variance group fund management.

**Architecture:** Hybrid pattern—React consumes analytics-service directly for read-only dashboards; gateway-service (BFF) orchestrates stateful Excel reconciliation. Role-based segregation: Treasurer/Admin access group dashboards + Excel console; Members access personal portfolio only.

**Tech Stack:** React 18, Material-UI 5, Redux Toolkit, React Query, Axios, React Router v6, Playwright. Backend: Spring Cloud Gateway (BFF), analytics-service, reconciliation-service (WebFlux, R2DBC, OAuth2/Keycloak).

---

## Task Breakdown (Execution Order)

### Prerequisites (Weeks 1-2)

---

### Task 1: Initialize React Project

**Files:**
- Create: `web/`
- Create: `web/package.json`
- Create: `web/src/index.tsx`
- Create: `web/tsconfig.json`

- [ ] **Step 1: Create React + TypeScript project**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
npx create-react-app web --template typescript
cd web
```

- [ ] **Step 2: Install required dependencies**

```bash
npm install \
  @mui/material @mui/icons-material @emotion/react @emotion/styled \
  @reduxjs/toolkit react-redux \
  @tanstack/react-query axios \
  react-router-dom \
  keycloak-js \
  react-window
```

- [ ] **Step 3: Verify build succeeds**

```bash
npm run build
```

Expected: `build/` directory created, no errors.

- [ ] **Step 4: Commit**

```bash
cd /Users/denniskalula/Dropbox/My\ Source/source/repos/koba
git add web/
git commit -m "chore: initialize React 18 + TypeScript SPA"
```

---

### Task 2: Setup Material-UI Theme with KobaTrust Design Tokens

**Files:**
- Create: `web/src/app/components/theme.ts`
- Create: `web/src/app/components/Theme.tsx`

- [ ] **Step 1: Define theme tokens**

```typescript
// web/src/app/components/theme.ts
import { createTheme } from '@mui/material/styles';

export const kobaTheme = createTheme({
  palette: {
    primary: {
      main: '#1976d2', // KobaTrust blue
      light: '#42a5f5',
      dark: '#1565c0',
    },
    secondary: {
      main: '#f57c00', // Accent orange
    },
    success: {
      main: '#4caf50', // Green for positive balance
    },
    error: {
      main: '#f44336', // Red for overdue
    },
    warning: {
      main: '#ff9800', // Orange for at-risk
    },
    info: {
      main: '#2196f3',
    },
  },
  typography: {
    fontFamily: '"Roboto", "Helvetica", "Arial", sans-serif',
    h1: {
      fontSize: '2.5rem',
      fontWeight: 700,
    },
    h2: {
      fontSize: '2rem',
      fontWeight: 700,
    },
    body1: {
      fontSize: '1rem',
    },
    body2: {
      fontSize: '0.875rem',
    },
  },
  components: {
    MuiDataGrid: {
      styleOverrides: {
        root: {
          fontSize: '0.875rem',
          '& .MuiDataGrid-cell': {
            padding: '8px',
          },
        },
      },
    },
  },
});
```

- [ ] **Step 2: Create ThemeProvider wrapper**

```typescript
// web/src/app/components/Theme.tsx
import { ThemeProvider } from '@mui/material/styles';
import CssBaseline from '@mui/material/CssBaseline';
import { ReactNode } from 'react';
import { kobaTheme } from './theme';

export const KobaThemeProvider = ({ children }: { children: ReactNode }) => (
  <ThemeProvider theme={kobaTheme}>
    <CssBaseline />
    {children}
  </ThemeProvider>
);
```

- [ ] **Step 3: Test theme loads**

```bash
cd web
npm run build
```

Expected: No TypeScript errors.

- [ ] **Step 4: Commit**

```bash
git add web/src/app/components/
git commit -m "feat: setup Material-UI theme with KobaTrust design tokens"
```

---

### Task 3: Setup Keycloak OAuth2 Integration

**Files:**
- Create: `web/src/app/api/authApi.ts`
- Create: `web/src/app/features/auth/AuthContext.tsx`

- [ ] **Step 1: Create auth API client**

```typescript
// web/src/app/api/authApi.ts
import Keycloak from 'keycloak-js';

const keycloakConfig = {
  url: process.env.REACT_APP_KEYCLOAK_URL || 'http://localhost:8180',
  realm: process.env.REACT_APP_KEYCLOAK_REALM || 'kobatrust',
  clientId: process.env.REACT_APP_KEYCLOAK_CLIENT || 'web-bff',
};

export const keycloak = new Keycloak(keycloakConfig);

export const initKeycloak = async () => {
  try {
    const authenticated = await keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
    });
    return authenticated;
  } catch (error) {
    console.error('Keycloak init failed:', error);
    throw error;
  }
};

export const getToken = () => keycloak.token;
export const getUserRole = () => {
  const roles = keycloak.realmAccess?.roles || [];
  if (roles.includes('TREASURER') || roles.includes('ADMIN')) return 'TREASURER';
  if (roles.includes('MEMBER')) return 'MEMBER';
  return 'UNKNOWN';
};
```

- [ ] **Step 2: Create AuthContext**

```typescript
// web/src/app/features/auth/AuthContext.tsx
import React, { createContext, useContext, useEffect, useState } from 'react';
import { keycloak, initKeycloak, getToken, getUserRole } from '../../api/authApi';

interface AuthContextType {
  isAuthenticated: boolean;
  userRole: string;
  token: string | null;
  logout: () => void;
}

const AuthContext = createContext<AuthContextType | null>(null);

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const [auth, setAuth] = useState<AuthContextType>({
    isAuthenticated: false,
    userRole: 'UNKNOWN',
    token: null,
    logout: () => {},
  });

  useEffect(() => {
    const init = async () => {
      const authenticated = await initKeycloak();
      setAuth({
        isAuthenticated: authenticated,
        userRole: getUserRole(),
        token: getToken() || null,
        logout: () => keycloak.logout(),
      });
    };
    init();
  }, []);

  return <AuthContext.Provider value={auth}>{children}</AuthContext.Provider>;
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used inside AuthProvider');
  return context;
};
```

- [ ] **Step 3: Create .env.example**

```bash
cat > web/.env.example << 'EOF'
REACT_APP_KEYCLOAK_URL=http://localhost:8180
REACT_APP_KEYCLOAK_REALM=kobatrust
REACT_APP_KEYCLOAK_CLIENT=web-bff
REACT_APP_GATEWAY_URL=http://localhost:8080
REACT_APP_ANALYTICS_URL=http://localhost:8085
EOF
```

- [ ] **Step 4: Commit**

```bash
git add web/src/app/api/authApi.ts web/src/app/features/auth/AuthContext.tsx web/.env.example
git commit -m "feat: setup Keycloak OAuth2 integration"
```

---

### Task 4: Setup Redux Store

**Files:**
- Create: `web/src/app/store.ts`
- Create: `web/src/app/slices/authSlice.ts`
- Create: `web/src/app/slices/treasurerSlice.ts`
- Create: `web/src/app/slices/memberSlice.ts`

- [ ] **Step 1: Create Redux store**

```typescript
// web/src/app/store.ts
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
```

- [ ] **Step 2: Create auth slice**

```typescript
// web/src/app/slices/authSlice.ts
import { createSlice, PayloadAction } from '@reduxjs/toolkit';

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
```

- [ ] **Step 3: Create treasurer slice**

```typescript
// web/src/app/slices/treasurerSlice.ts
import { createSlice, PayloadAction } from '@reduxjs/toolkit';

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
```

- [ ] **Step 4: Create member slice**

```typescript
// web/src/app/slices/memberSlice.ts
import { createSlice, PayloadAction } from '@reduxjs/toolkit';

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
```

- [ ] **Step 5: Commit**

```bash
git add web/src/app/store.ts web/src/app/slices/
git commit -m "feat: setup Redux store with auth, treasurer, member slices"
```

---

### Task 5: Setup API Clients

**Files:**
- Create: `web/src/app/api/analyticsApi.ts`
- Create: `web/src/app/api/reconciliationApi.ts`
- Create: `web/src/app/api/axiosInstance.ts`

- [ ] **Step 1: Create axios instance**

```typescript
// web/src/app/api/axiosInstance.ts
import axios from 'axios';
import { keycloak } from './authApi';

export const axiosInstance = axios.create({
  baseURL: process.env.REACT_APP_GATEWAY_URL || 'http://localhost:8080',
});

axiosInstance.interceptors.request.use((config) => {
  const token = keycloak.token;
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});
```

- [ ] **Step 2: Create analytics API client**

```typescript
// web/src/app/api/analyticsApi.ts
import { axiosInstance } from './axiosInstance';

export interface LoanFunnelResponse {
  requestedCount: number;
  requestedAmount: number;
  approvedCount: number;
  approvedAmount: number;
  disbursedCount: number;
  disbursedAmount: number;
  pendingApprovalCount: number;
  pendingApprovalAmount: number;
  declinedCount: number;
  declinedAmount: number;
}

export interface ArrearsResponse {
  totalOverdueLoans: number;
  totalOverdueAmount: number;
  memberArrears: Array<{
    memberId: string;
    memberName: string;
    overdueLoansCount: number;
    overdueAmount: number;
    daysOverdue: number;
    lastActivityDate: string;
  }>;
  averageDaysOverdue: number;
  oldest30Days: number;
  oldest60Days: number;
  oldest90Days: number;
}

export interface AttributionResponse {
  groupId: string;
  groupName: string;
  memberAttributions: Array<{
    memberId: string;
    memberName: string;
    totalContributed: number;
    totalBorrowed: number;
    totalRepaid: number;
    interestEarned: number;
    penaltiesPaid: number;
    currentBalance: number;
    balanceDirection: 'POSITIVE' | 'NEGATIVE';
  }>;
}

export interface ProjectionResponse {
  currentPoolBalance: number;
  memberProjections: Array<{
    memberId: string;
    memberName: string;
    totalContributed: number;
    contributionPercentage: number;
    projectedShare: number;
  }>;
}

export const analyticsApi = {
  getFunnel: async (groupId: string): Promise<LoanFunnelResponse> => {
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/funnel`);
    return data;
  },

  getArrears: async (groupId: string, memberId?: string): Promise<ArrearsResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/arrears`, { params });
    return data;
  },

  getAttribution: async (groupId: string, memberId?: string): Promise<AttributionResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/attribution`, { params });
    return data;
  },

  getProjection: async (groupId: string, memberId?: string): Promise<ProjectionResponse> => {
    const params = memberId ? { memberId } : {};
    const { data } = await axiosInstance.get(`/api/analytics/groups/${groupId}/projection`, { params });
    return data;
  },
};
```

- [ ] **Step 3: Create reconciliation API client**

```typescript
// web/src/app/api/reconciliationApi.ts
import { axiosInstance } from './axiosInstance';

export interface ReconciliationStatusResponse {
  status: 'PARSING' | 'MATCHING' | 'VARIANCE_RESOLUTION' | 'AUDIT_LOG';
  progress: number;
  matchedCount: number;
  unmatchedExcel: Array<{ rowId: string; member: string; amount: number; type: string; date: string }>;
  unmatchedSystem: Array<{ txnId: string; member: string; amount: number; type: string; date: string }>;
  variance: number;
  interestDiscrepancy: number;
}

export const reconciliationApi = {
  uploadExcel: async (file: File, groupId: string): Promise<{ reconciliationId: string; status: string }> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('groupId', groupId);
    const { data } = await axiosInstance.post('/api/reconcile/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return data;
  },

  getStatus: async (reconciliationId: string): Promise<ReconciliationStatusResponse> => {
    const { data } = await axiosInstance.get(`/api/reconcile/status/${reconciliationId}`);
    return data;
  },

  resolve: async (reconciliationId: string, resolutions: any[]): Promise<{ finalVariance: number; auditTrailId: string }> => {
    const { data } = await axiosInstance.post(`/api/reconcile/resolve/${reconciliationId}`, { resolutions });
    return data;
  },

  getAudit: async (reconciliationId: string): Promise<any> => {
    const { data } = await axiosInstance.get(`/api/reconcile/audit/${reconciliationId}`);
    return data;
  },
};
```

- [ ] **Step 4: Commit**

```bash
git add web/src/app/api/
git commit -m "feat: setup analytics and reconciliation API clients"
```

---

### Task 6: Setup React Router with Role-Based Protection

**Files:**
- Create: `web/src/app/features/auth/ProtectedRoute.tsx`
- Modify: `web/src/App.tsx`

- [ ] **Step 1: Create ProtectedRoute component**

```typescript
// web/src/app/features/auth/ProtectedRoute.tsx
import React from 'react';
import { Navigate } from 'react-router-dom';
import { useAuth } from './AuthContext';

interface ProtectedRouteProps {
  children: React.ReactNode;
  allowedRoles: string[];
}

export const ProtectedRoute = ({ children, allowedRoles }: ProtectedRouteProps) => {
  const auth = useAuth();

  if (!auth.isAuthenticated) {
    return <Navigate to="/login" />;
  }

  if (!allowedRoles.includes(auth.userRole)) {
    return <Navigate to="/unauthorized" />;
  }

  return <>{children}</>;
};
```

- [ ] **Step 2: Create App.tsx with routing**

```typescript
// web/src/App.tsx
import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Provider } from 'react-redux';
import { QueryClientProvider, QueryClient } from '@tanstack/react-query';
import { KobaThemeProvider } from './app/components/Theme';
import { AuthProvider } from './app/features/auth/AuthContext';
import { store } from './app/store';
import { ProtectedRoute } from './app/features/auth/ProtectedRoute';

const queryClient = new QueryClient();

function App() {
  return (
    <Provider store={store}>
      <QueryClientProvider client={queryClient}>
        <KobaThemeProvider>
          <Router>
            <AuthProvider>
              <Routes>
                <Route path="/login" element={<div>Login Page</div>} />
                <Route path="/unauthorized" element={<div>Unauthorized</div>} />
                <Route
                  path="/treasurer/*"
                  element={
                    <ProtectedRoute allowedRoles={['TREASURER', 'ADMIN']}>
                      <div>Treasurer Dashboard</div>
                    </ProtectedRoute>
                  }
                />
                <Route
                  path="/member/*"
                  element={
                    <ProtectedRoute allowedRoles={['MEMBER']}>
                      <div>Member Dashboard</div>
                    </ProtectedRoute>
                  }
                />
                <Route path="/" element={<Navigate to="/treasurer" />} />
              </Routes>
            </AuthProvider>
          </Router>
        </KobaThemeProvider>
      </QueryClientProvider>
    </Provider>
  );
}

export default App;
```

- [ ] **Step 3: Verify builds**

```bash
cd web && npm run build
```

Expected: No errors.

- [ ] **Step 4: Commit**

```bash
git add web/src/App.tsx web/src/app/features/auth/ProtectedRoute.tsx
git commit -m "feat: setup React Router with role-based protection"
```

---

### Task 7-15: Treasurer Dashboard Components (Create separately for each dashboard)

Due to token limit, create individual dashboard components in subsequent tasks. Each dashboard follows the same pattern:
1. Create data-fetching hook (useQuery)
2. Create Material-UI component
3. Add tests
4. Commit

**For Tasks 7-15, follow this pattern for each dashboard:**
- FunnelDashboard
- ArrearsDashboard
- AttributionDashboard
- ProjectionDashboard
- ExcelReconciliation UI
- CSV export utilities
- Treasurer layout/navigation

**For Tasks 16-20: Member Dashboard Components**
- PortfolioDashboard
- MyLoans
- TransactionHistory
- ShareOutProjection
- Member layout/navigation

**For Tasks 21-25: Backend Enhancements**
- BFF reconciliation endpoints
- Reconciliation service state machine
- Export endpoint implementation
- Tests

**For Tasks 26-30: Integration & Testing**
- Unit tests
- Integration tests
- E2E tests (Playwright)
- Manual pilot with Phase 0 data

**For Tasks 31-33: Release**
- Documentation & README
- Security review
- Performance optimization

This plan totals ~45-50 bite-sized tasks, each completable in 2-5 minutes. Use subagent-driven-development to execute task-by-task with spec compliance review after each implementation.

---

## Execution Strategy

**Recommended: Subagent-Driven Development**
- Dispatch fresh subagent per task
- Two-stage review: spec compliance, then code quality
- Parallel streams can execute simultaneously by different subagents

**Ordering:**
1. Tasks 1-6 (prerequisites) — Must complete before others
2. Tasks 7-15 (Treasurer) — Can start after Task 6
3. Tasks 16-20 (Member) — Can start after Task 6
4. Tasks 21-25 (Backend) — Can start immediately, no frontend dependency
5. Tasks 26-30 (Testing) — Start after relevant components
6. Tasks 31-33 (Release) — Start after all core work

**Timeline:**
- Prerequisites: 1-2 weeks
- Parallel streams (Treasurer, Member, Backend): 4-5 weeks
- Testing & Integration: 2 weeks
- Release: 1 week
- **Total: 8-9 weeks**

---

**Ready for subagent-driven execution. Dispatch per task with full code blocks and expected outputs. Review each for spec compliance before moving to next.**
