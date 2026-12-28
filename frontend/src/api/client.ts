const TOKEN_KEY = 'contaria_token';
const USER_KEY = 'contaria_user';

export interface SucursalInfo {
  id: number;
  codigo: string;
  nombre: string;
}

export interface UsuarioSesion {
  id: number;
  username: string;
  nombreCompleto: string;
  rol: string;
  sucursales: SucursalInfo[];
}

export interface LoginResponse {
  token: string;
  tipo: string;
  expiraEnMs: number;
  usuario: UsuarioSesion;
}

export function getStoredToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function getStoredUser(): UsuarioSesion | null {
  const raw = localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as UsuarioSesion;
  } catch {
    return null;
  }
}

export function saveSession(token: string, user: UsuarioSesion): void {
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearSession(): void {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const token = getStoredToken();
  const headers = new Headers(options.headers || {});

  if (!headers.has('Content-Type') && options.body) {
    headers.set('Content-Type', 'application/json');
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const res = await fetch(path, { ...options, headers });

  if (res.status === 401) {
    clearSession();
    window.dispatchEvent(new Event('contaria:unauthorized'));
    throw new Error('Sesión expirada o credenciales inválidas');
  }

  if (!res.ok) {
    let msg = `Error ${res.status}`;
    try {
      const errBody = await res.json();
      msg = errBody.error || errBody.message || msg;
    } catch {
      // mantener mensaje por defecto
    }
    throw new Error(msg);
  }

  if (res.status === 204) {
    return undefined as T;
  }

  return res.json() as Promise<T>;
}
