import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { ToastStack } from './components/ui.jsx';

export const SERVICES = {
  site: { port: 8083, label: 'ms-site', icon: 'pin', check: '/sites' },
  campaign: { port: 8082, label: 'ms-campaign', icon: 'tree', check: '/campaigns' },
  volunteer: { port: 8081, label: 'ms-volunteer', icon: 'users', check: '/volunteers/1' },
  weather: { port: 8085, label: 'ms-weather', icon: 'cloud', check: '/weather/best-months' },
  reward: { port: 8084, label: 'ms-reward', icon: 'trophy', check: '/rewards/leaderboard' },
};

const DEFAULT_GATEWAY = 'http://localhost:8080/api';
const ApiContext = createContext(null);

export function ApiProvider({ children }) {
  const [mode, setMode] = useState(() => localStorage.getItem('gc_mode') || 'gateway');
  const [gatewayUrl, setGatewayUrl] = useState(() => localStorage.getItem('gc_gateway_url') || DEFAULT_GATEWAY);
  const [token, setToken] = useState(() => sessionStorage.getItem('gc_jwt') || null);
  const [user, setUser] = useState(() => sessionStorage.getItem('gc_user') || '');
  const [manualLogout, setManualLogout] = useState(false);
  const [toasts, setToasts] = useState([]);

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const toast = useCallback((message, kind = 'ok') => {
    const id = `${Date.now()}-${Math.random()}`;
    setToasts((prev) => [...prev, { id, message, kind }]);
    setTimeout(() => dismissToast(id), 4500);
  }, [dismissToast]);

  const gatewayRoot = useCallback(
    () => gatewayUrl.trim().replace(/\/+$/, '').replace(/\/api$/, ''),
    [gatewayUrl],
  );

  const serviceUrl = useCallback(
    (service, path = '') => {
      const base = mode === 'gateway'
        ? gatewayUrl.trim().replace(/\/+$/, '')
        : `http://localhost:${SERVICES[service].port}`;
      return base + (path ? (path.startsWith('/') ? path : `/${path}`) : '');
    },
    [mode, gatewayUrl],
  );

  const clearAuth = useCallback(() => {
    setToken(null);
    setUser('');
    sessionStorage.removeItem('gc_jwt');
    sessionStorage.removeItem('gc_user');
  }, []);

  const login = useCallback(async (username, password) => {
    const response = await fetch(`${gatewayRoot()}/api/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
      body: JSON.stringify({ username, password }),
    });
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      clearAuth();
      throw new Error(`Connexion refusée (${response.status}) — ${data.message || data.error || 'identifiants invalides'}`);
    }
    setToken(data.accessToken);
    setUser(data.username);
    setManualLogout(false);
    sessionStorage.setItem('gc_jwt', data.accessToken);
    sessionStorage.setItem('gc_user', data.username);
    toast(`Connecté à la Gateway : ${data.username}`);
    return data;
  }, [gatewayRoot, clearAuth, toast]);

  const logout = useCallback(() => {
    setManualLogout(true);
    clearAuth();
  }, [clearAuth]);

  // Connexion automatique avec le compte de démonstration en mode Gateway.
  useEffect(() => {
    if (mode === 'gateway' && !token && !manualLogout) {
      login('admin', 'admin123').catch(() => {});
    }
  }, [mode, token, manualLogout, login]);

  useEffect(() => { localStorage.setItem('gc_mode', mode); }, [mode]);
  useEffect(() => { localStorage.setItem('gc_gateway_url', gatewayUrl); }, [gatewayUrl]);

  const api = useCallback(async (service, path, options = {}) => {
    const hasBody = options.body !== undefined && options.body !== null;
    const headers = {
      Accept: 'application/json',
      ...(hasBody && typeof options.body !== 'string' ? { 'Content-Type': 'application/json' } : {}),
      ...(mode === 'gateway' && token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    };
    const init = { ...options, headers };
    if (hasBody && typeof init.body !== 'string') init.body = JSON.stringify(init.body);

    const url = serviceUrl(service, path);
    let response;
    try {
      response = await fetch(url, init);
    } catch {
      throw new Error(`${SERVICES[service].label} injoignable (${url})`);
    }
    if (response.status === 204) return null;
    const text = await response.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = text; }

    // Ne pas effacer le jeton sur le 401 d'une requete envoyee SANS jeton :
    // ces requetes partent avant la fin de la connexion automatique et leur
    // reponse tardive effacerait le JWT qui vient d'etre enregistre.
    if (response.status === 401 && mode === 'gateway' && token) {
      clearAuth();
      throw new Error('Session Gateway expirée — reconnectez-vous');
    }
    if (!response.ok) {
      const detail = data && typeof data === 'object'
        ? (data.message || data.detail || data.title || JSON.stringify(data))
        : data;
      throw new Error(`${response.status} — ${detail || response.statusText}`);
    }
    return data;
  }, [mode, token, serviceUrl, clearAuth]);

  const value = useMemo(() => ({
    mode, setMode, gatewayUrl, setGatewayUrl,
    token, user, login, logout, api, serviceUrl, toast,
  }), [mode, gatewayUrl, token, user, login, logout, api, serviceUrl, toast]);

  return (
    <ApiContext.Provider value={value}>
      {children}
      <ToastStack toasts={toasts} onDismiss={dismissToast} />
    </ApiContext.Provider>
  );
}

export function useApi() {
  return useContext(ApiContext);
}
