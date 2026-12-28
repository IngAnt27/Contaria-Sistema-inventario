import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import {
  apiFetch,
  clearSession,
  getStoredToken,
  getStoredUser,
  saveSession,
  type LoginResponse,
  type SucursalInfo,
  type UsuarioSesion,
} from '../api/client';

interface AuthContextValue {
  token: string | null;
  usuario: UsuarioSesion | null;
  sucursalActiva: SucursalInfo | null;
  setSucursalActiva: (s: SucursalInfo) => void;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => getStoredToken());
  const [usuario, setUsuario] = useState<UsuarioSesion | null>(() => getStoredUser());
  const [sucursalActiva, setSucursalActiva] = useState<SucursalInfo | null>(() => {
    const u = getStoredUser();
    return u?.sucursales?.[0] ?? null;
  });

  useEffect(() => {
    const onUnauthorized = () => {
      setToken(null);
      setUsuario(null);
      setSucursalActiva(null);
    };
    window.addEventListener('contaria:unauthorized', onUnauthorized);
    return () => window.removeEventListener('contaria:unauthorized', onUnauthorized);
  }, []);

  const login = async (username: string, password: string) => {
    const data = await apiFetch<LoginResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: JSON.stringify({ username, password }),
    });
    saveSession(data.token, data.usuario);
    setToken(data.token);
    setUsuario(data.usuario);
    setSucursalActiva(data.usuario.sucursales?.[0] ?? null);
  };

  const logout = () => {
    clearSession();
    setToken(null);
    setUsuario(null);
    setSucursalActiva(null);
  };

  return (
    <AuthContext.Provider
      value={{ token, usuario, sucursalActiva, setSucursalActiva, login, logout }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth debe usarse dentro de AuthProvider');
  return ctx;
}
