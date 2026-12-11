import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { getEnv } from './utils/Env';

/** The signed-in user, as `/api/auth/me`, `/login` and `/register` return it. */
export interface User {
  id: number;
  email: string;
  username: string;
}

/** Data of the register form. */
export interface RegisterData {
  email: string;
  username: string;
  password: string;
}

type AuthStatus = 'loading' | 'ready';

interface AuthContextValue {
  /** The signed-in user, or null for a visitor. */
  user: User | null;
  /** 'loading' until the session check of the first load answers. */
  status: AuthStatus;
  /** Creates the account and signs in. Throws {@link AuthError}. */
  register: (data: RegisterData) => Promise<User>;
  /** Signs in. Throws {@link AuthError}. */
  login: (email: string, password: string) => Promise<User>;
  /** Ends the session. */
  logout: () => Promise<void>;
}

/**
 * Error from the auth API: 400 has field errors (`fieldErrors`), 401 bad credentials, 409 duplicate user,
 * 0 network failure.
 */
export class AuthError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'AuthError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

const AUTH_URL = `${getEnv().API_BASE_URL}/auth`;

// The session lives in the JSESSIONID cookie, so every call sends credentials (docs/decisions.md D17).
const request = async (method: 'GET' | 'POST', path: string, body?: unknown): Promise<Response> => {
  try {
    return await fetch(`${AUTH_URL}${path}`, {
      method,
      credentials: 'include',
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new AuthError(0, 'Could not reach the server. Try again later.');
  }
};

const readUser = async (response: Response): Promise<User> => {
  if (response.ok) {
    return (await response.json()) as User;
  }
  const data = (await response.json().catch(() => ({}))) as { message?: string; errors?: Record<string, string> };
  throw new AuthError(response.status, data.message ?? 'Something went wrong. Try again.', data.errors);
};

const AuthContext = createContext<AuthContextValue | null>(null);

/**
 * Keeps the signed-in user for the whole app. On load it asks `/api/auth/me` to restore the session after a reload.
 * Wrap the app with it and read it with {@link useAuth}.
 */
export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [user, setUser] = useState<User | null>(null);
  const [status, setStatus] = useState<AuthStatus>('loading');

  // Restore the session after a page reload: 200 means signed in, anything else signed out.
  useEffect(() => {
    request('GET', '/me')
      .then((response) => (response.ok ? readUser(response) : null))
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setStatus('ready'));
  }, []);

  const register = useCallback(async (data: RegisterData) => {
    const newUser = await readUser(await request('POST', '/register', data));
    setUser(newUser);
    return newUser;
  }, []);

  const login = useCallback(async (email: string, password: string) => {
    const loggedUser = await readUser(await request('POST', '/login', { email, password }));
    setUser(loggedUser);
    return loggedUser;
  }, []);

  const logout = useCallback(async () => {
    await request('POST', '/logout');
    setUser(null);
  }, []);

  const value = useMemo(() => ({ user, status, register, login, logout }), [user, status, register, login, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

/**
 * The signed-in user and the register, login and logout actions.
 * @throws Error when used outside an {@link AuthProvider}
 */
export const useAuth = (): AuthContextValue => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside an AuthProvider');
  }
  return context;
};
