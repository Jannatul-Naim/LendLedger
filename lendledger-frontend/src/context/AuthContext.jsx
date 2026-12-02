// AuthContext keeps "who is logged in" for the whole app.
// Any component can call useAuth() to get { user, login, register, logout, updateUser }.
import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { loginUser, registerUser } from '../api/authApi';
import { getMe } from '../api/userApi';
import { TOKEN_KEY, USER_KEY } from '../api/axios';

const AuthContext = createContext(null);

function readStoredUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => (localStorage.getItem(TOKEN_KEY) ? readStoredUser() : null));
  // true while we check a stored token with the backend on first load
  const [checking, setChecking] = useState(() => Boolean(localStorage.getItem(TOKEN_KEY)));

  const saveSession = (authResponse) => {
    localStorage.setItem(TOKEN_KEY, authResponse.token);
    localStorage.setItem(USER_KEY, JSON.stringify(authResponse.user));
    setUser(authResponse.user);
  };

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  /** Replace the stored user after a profile change. */
  const updateUser = useCallback((newUser) => {
    localStorage.setItem(USER_KEY, JSON.stringify(newUser));
    setUser(newUser);
  }, []);

  const login = async (email, password) => saveSession(await loginUser({ email, password }));

  const register = async (data) => saveSession(await registerUser(data));

  // On first load: if a token is stored, ask the backend who we are (also checks the token is still valid).
  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return;
    getMe()
      .then(updateUser)
      .catch(() => logout())
      .finally(() => setChecking(false));
  }, [logout, updateUser]);

  // The Axios interceptor fires this event when the backend answers 401.
  useEffect(() => {
    window.addEventListener('auth:logout', logout);
    return () => window.removeEventListener('auth:logout', logout);
  }, [logout]);

  const value = { user, isAuthenticated: Boolean(user), checking, login, register, logout, updateUser };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside <AuthProvider>');
  }
  return context;
}
