import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Provider } from 'react-redux';
import { QueryClientProvider, QueryClient } from '@tanstack/react-query';
import { KobaThemeProvider } from './app/components/Theme.tsx';
import { AuthProvider } from './app/features/auth/AuthContext';
import { store } from './app/store';
import { ProtectedRoute } from './app/features/auth/ProtectedRoute';
import { MemberLayout } from './app/features/member/MemberLayout';
import { PortfolioDashboard } from './app/features/member/dashboards/PortfolioDashboard';
import { MyLoans } from './app/features/member/dashboards/MyLoans';
import { TransactionHistory } from './app/features/member/dashboards/TransactionHistory';
import { ShareOutProjection } from './app/features/member/dashboards/ShareOutProjection';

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
                  path="/member"
                  element={
                    <ProtectedRoute allowedRoles={['MEMBER', 'ADMIN']}>
                      <MemberLayout />
                    </ProtectedRoute>
                  }
                >
                  <Route index element={<PortfolioDashboard />} />
                  <Route path="loans" element={<MyLoans />} />
                  <Route path="transactions" element={<TransactionHistory />} />
                  <Route path="projection" element={<ShareOutProjection />} />
                </Route>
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
