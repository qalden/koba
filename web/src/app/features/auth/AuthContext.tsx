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
      try {
        const authenticated = await initKeycloak();
        setAuth({
          isAuthenticated: authenticated,
          userRole: getUserRole(),
          token: getToken() || null,
          logout: () => keycloak.logout(),
        });
      } catch (err) {
        console.error('Authentication initialization failed:', err);
        // Set error state if needed for UI feedback
      }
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
