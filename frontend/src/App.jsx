import { useCallback, useEffect, useState } from 'react';
import { SERVICES, useApi } from './api.jsx';
import Icon from './components/Icon.jsx';
import { Badge, Button } from './components/ui.jsx';
import Overview from './views/Overview.jsx';
import Sites from './views/Sites.jsx';
import Campaigns from './views/Campaigns.jsx';
import Volunteers from './views/Volunteers.jsx';
import Weather from './views/Weather.jsx';
import Rewards from './views/Rewards.jsx';

const NAV = [
  { id: 'overview', label: 'Vue d’ensemble', icon: 'grid', group: 'Pilotage' },
  { id: 'sites', label: 'Sites', icon: 'pin', tag: 'ms-site', group: 'Gestion' },
  { id: 'campaigns', label: 'Campagnes', icon: 'tree', tag: 'ms-campaign', group: 'Gestion' },
  { id: 'volunteers', label: 'Bénévoles', icon: 'users', tag: 'ms-volunteer', group: 'Gestion' },
  { id: 'weather', label: 'Météo & conseils', icon: 'cloud', tag: 'ms-weather', group: 'Intelligence' },
  { id: 'rewards', label: 'Récompenses', icon: 'trophy', tag: 'ms-reward', group: 'Intelligence' },
];

export default function App() {
  const { mode, setMode, gatewayUrl, setGatewayUrl, token, user, login, logout, api, toast } = useApi();
  const [tab, setTab] = useState('overview');
  const [showLogin, setShowLogin] = useState(false);
  const [credentials, setCredentials] = useState({ username: 'admin', password: 'admin123' });
  const [refreshing, setRefreshing] = useState(false);
  const [weatherTarget, setWeatherTarget] = useState(null);
  const [store, setStore] = useState({
    health: [],
    sites: [],
    campaigns: [],
    months: [],
    rules: null,
    leaderboard: [],
    volunteerId: '1',
    volunteer: null,
    registrations: [],
  });

  const update = useCallback((patch) => setStore((prev) => ({ ...prev, ...patch })), []);

  const checkHealth = useCallback(async () => {
    const results = await Promise.all(Object.entries(SERVICES).map(async ([key, s]) => {
      const start = performance.now();
      try {
        await api(key, s.check);
        return { key, ...s, status: 'UP', latency: Math.round(performance.now() - start) };
      } catch {
        return { key, ...s, status: 'DOWN', latency: Math.round(performance.now() - start) };
      }
    }));
    update({ health: results });
    return results;
  }, [api, update]);

  const loadVolunteer = useCallback(async (id) => {
    if (id === undefined || id === null || id === '') return;
    try {
      const volunteer = await api('volunteer', `/volunteers/${id}`);
      const registrations = await api('volunteer', `/volunteers/${id}/registrations`);
      update({ volunteer, registrations, volunteerId: String(id) });
      return volunteer;
    } catch (e) {
      update({ volunteer: null, registrations: [] });
      throw e;
    }
  }, [api, update]);

  const refreshAll = useCallback(async () => {
    setRefreshing(true);
    const [health, sites, campaigns, months, rules, leaderboard] = await Promise.all([
      checkHealth(),
      api('site', '/sites').catch(() => store.sites),
      api('campaign', '/campaigns').catch(() => store.campaigns),
      api('weather', '/weather/best-months').catch(() => store.months),
      api('weather', '/weather/rules').catch(() => store.rules),
      api('reward', '/rewards/leaderboard').catch(() => store.leaderboard),
    ]);
    update({ health, sites, campaigns, months, rules, leaderboard });
    if (store.volunteer) loadVolunteer(store.volunteer.id).catch(() => {});
    setRefreshing(false);
  }, [checkHealth, api, update, loadVolunteer, store.sites, store.campaigns, store.months, store.rules, store.leaderboard, store.volunteer]);

  // Recharge les donnees des que le mode, l'URL ou le jeton JWT change
  // (en mode Gateway, la connexion automatique fournit le jeton apres le premier rendu).
  useEffect(() => { refreshAll(); }, [mode, gatewayUrl, token]);

  const submitLogin = async (e) => {
    e.preventDefault();
    try {
      await login(credentials.username.trim(), credentials.password);
      setShowLogin(false);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
  };

  const openWeatherAdvice = async (campaignId) => {
    setWeatherTarget(String(campaignId));
    setTab('weather');
  };

  const upCount = store.health.filter((s) => s.status === 'UP').length;
  const shared = { store, update, refreshAll, checkHealth, loadVolunteer, setTab, openWeatherAdvice, weatherTarget, setWeatherTarget };

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark"><Icon name="leaf" size={26} /></span>
          <div>
            <strong>GreenCampus</strong>
            <span>Plantation d’arbres</span>
          </div>
        </div>

        <nav className="nav" aria-label="Navigation principale">
          {['Pilotage', 'Gestion', 'Intelligence'].map((group) => (
            <div className="nav-group" key={group}>
              <p className="nav-group-title">{group}</p>
              {NAV.filter((item) => item.group === group).map((item) => (
                <button
                  key={item.id}
                  type="button"
                  className={`nav-item ${tab === item.id ? 'active' : ''}`}
                  onClick={() => setTab(item.id)}
                >
                  <Icon name={item.icon} size={18} />
                  <span className="nav-label">{item.label}</span>
                  {item.tag && <span className="nav-tag">{item.tag}</span>}
                </button>
              ))}
            </div>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="health-summary">
            <span className={`pulse ${upCount === 5 ? 'pulse-ok' : 'pulse-warn'}`} />
            <div>
              <strong>{upCount} / 5 services actifs</strong>
              <span>Eureka · Gateway · Kafka</span>
            </div>
          </div>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-title">
            <h1>{NAV.find((n) => n.id === tab)?.label}</h1>
            <p>Plateforme collaborative de campagnes de plantation</p>
          </div>

          <div className="topbar-controls">
            <label className="mode-switch">
              <Icon name="shield" size={15} />
              <select value={mode} onChange={(e) => setMode(e.target.value)} aria-label="Mode d’accès aux API">
                <option value="gateway">API Gateway (/api)</option>
                <option value="direct">Direct (8081–8085)</option>
              </select>
            </label>

            {mode === 'gateway' && (
              <input
                className="gateway-input"
                value={gatewayUrl}
                onChange={(e) => setGatewayUrl(e.target.value)}
                aria-label="URL de la Gateway"
                placeholder="http://localhost:8080/api"
              />
            )}

            {mode === 'gateway' && (
              user ? (
                <button type="button" className="user-chip" onClick={() => setShowLogin((v) => !v)} title="Changer de compte">
                  <Icon name="shield" size={15} />
                  <span>{user}</span>
                  <Icon name="logout" size={14} />
                </button>
              ) : (
                <Button variant="ghost" size="sm" icon="shield" onClick={() => setShowLogin((v) => !v)}>Connexion</Button>
              )
            )}

            <Button variant="ghost" size="sm" icon="refresh" onClick={refreshAll} disabled={refreshing}>
              {refreshing ? 'Actualisation…' : 'Actualiser'}
            </Button>
          </div>

          {showLogin && mode === 'gateway' && (
            <form className="login-popover" onSubmit={submitLogin}>
              <div className="login-popover-head">
                <strong>Connexion à la Gateway</strong>
                <button type="button" onClick={() => setShowLogin(false)} aria-label="Fermer"><Icon name="x" size={15} /></button>
              </div>
              <div className="login-popover-fields">
                <input value={credentials.username} onChange={(e) => setCredentials((c) => ({ ...c, username: e.target.value }))}
                  placeholder="Utilisateur" aria-label="Utilisateur" required />
                <input type="password" value={credentials.password} onChange={(e) => setCredentials((c) => ({ ...c, password: e.target.value }))}
                  placeholder="Mot de passe" aria-label="Mot de passe" required />
                <Button type="submit" size="sm" icon="shield">Se connecter</Button>
              </div>
              <p className="muted small">Comptes : admin / admin123 · organisateur / organisateur123 · benevole / benevole123</p>
              {user && <button type="button" className="link-btn" onClick={() => { logout(); setShowLogin(false); }}>Se déconnecter</button>}
            </form>
          )}
        </header>

        <main className="content">
          {tab === 'overview' && <Overview {...shared} />}
          {tab === 'sites' && <Sites {...shared} />}
          {tab === 'campaigns' && <Campaigns {...shared} />}
          {tab === 'volunteers' && <Volunteers {...shared} />}
          {tab === 'weather' && <Weather {...shared} />}
          {tab === 'rewards' && <Rewards {...shared} />}
        </main>

        <footer className="app-footer">
          <span>GreenCampus · Microservices Spring Boot + Kafka + Eureka</span>
          <Badge status={mode === 'gateway' ? 'UP' : 'OPEN'} label={mode === 'gateway' ? 'Via API Gateway' : 'Accès direct'} />
        </footer>
      </div>
    </div>
  );
}
