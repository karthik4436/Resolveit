import axios from 'axios';

let accessToken = null;
localStorage.removeItem("token"); localStorage.removeItem("user");
export const setToken = value => { accessToken = value; };
const api = axios.create({
    baseURL: import.meta.env.VITE_API_URL ||
        (import.meta.env.DEV ? 'http://localhost:8080/api' : '/api')
});

// Attach the JWT to every request except login/register.
api.interceptors.request.use((c) => {
  const token = accessToken;
  if (token && !c.url?.startsWith('/auth/')) c.headers.Authorization = `Bearer ${token}`;
  return c;
});

// An expired/invalid token on a protected call means the session is over.
api.interceptors.response.use(
  (r) => r,
  (e) => {
    if (e.response?.status === 401 && !e.config?.url?.startsWith('/auth/')) {
      window.dispatchEvent(new Event('auth-expired'));
    }
    return Promise.reject(e);
  }
);

export default api;
