import { createContext, useContext, useState } from 'react';

const AuthContext = createContext(null);

const STORAGE_KEY = 'turnos_auth';

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(() => {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved ? JSON.parse(saved) : null;
  });

  const saveSession = (authResponse) => {
    // authResponse: { token, comercioId, nombreComercial, slugUrl, email }
    localStorage.setItem('token', authResponse.token);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(authResponse));
    setAuth(authResponse);
  };

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem(STORAGE_KEY);
    setAuth(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user: auth,
        isAuthenticated: Boolean(auth?.token),
        saveSession,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth debe usarse dentro de un AuthProvider');
  return context;
};