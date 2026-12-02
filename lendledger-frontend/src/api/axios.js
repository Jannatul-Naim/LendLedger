// One shared Axios instance for the whole app.
// - baseURL points to the Spring Boot backend
// - the REQUEST interceptor adds "Authorization: Bearer <token>" automatically
// - the RESPONSE interceptor logs the user out when the backend says 401 (token expired/invalid)
import axios from 'axios';

export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';
export const TOKEN_KEY = 'lendledger_token';
export const USER_KEY = 'lendledger_user';

const api = axios.create({
  baseURL: `${API_URL}/api`,
  timeout: 15000,
  // NOTE: no default Content-Type. Axios picks application/json for objects and
  // multipart/form-data (with the correct boundary) for FormData automatically.
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status;
    const isAuthCall = error.config?.url?.startsWith('/auth/');
    if (status === 401 && !isAuthCall) {
      localStorage.removeItem(TOKEN_KEY);
      localStorage.removeItem(USER_KEY);
      // AuthContext listens for this event and clears the logged-in user.
      window.dispatchEvent(new Event('auth:logout'));
    }
    return Promise.reject(error);
  }
);

export default api;
