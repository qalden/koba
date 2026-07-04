import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { Provider } from 'react-redux';
import { QueryClientProvider, QueryClient } from '@tanstack/react-query';
import { KobaThemeProvider } from './app/components/Theme.tsx';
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
