import { useCallback, useEffect, useRef, useState } from 'react';
import gsap from 'gsap';
import { ForestBackground, ScrollProgress, refreshScroll, smoothScrollTo } from './forest.jsx';
import { SERVICES, useApi } from './api.jsx';
import Icon from './components/Icon.jsx';
import { Badge } from './components/ui.jsx';
import Overview from './views/Overview.jsx';
import Sites from './views/Sites.jsx';
import Campaigns from './views/Campaigns.jsx';
import Volunteers from './views/Volunteers.jsx';
import Weather from './views/Weather.jsx';
import Rewards from './views/Rewards.jsx';

const NAV = [
  { id: 'overview', label: 'Vue d’ensemble', dock: 'Ensemble', icon: 'grid', group: 'Pilotage' },
  { id: 'sites', label: 'Sites', dock: 'Sites', icon: 'pin', tag: 'ms-site', group: 'Gestion' },
  { id: 'campaigns', label: 'Campagnes', dock: 'Campagnes', icon: 'tree', tag: 'ms-campaign', group: 'Gestion' },
  { id: 'volunteers', label: 'Bénévoles', dock: 'Bénévoles', icon: 'users', tag: 'ms-volunteer', group: 'Gestion' },
  { id: 'weather', label: 'Météo & conseils', dock: 'Météo', icon: 'cloud', tag: 'ms-weather', group: 'Intelligence' },
  { id: 'rewards', label: 'Récompenses', dock: 'Récompenses', icon: 'trophy', tag: 'ms-reward', group: 'Intelligence' },
];

export default function App() {
  const { mode, setMode, gatewayUrl, setGatewayUrl, token, user, login, logout, api, toast } = useApi();
  const [tab, setTab] = useState('overview');
  const [showLogin, setShowLogin] = useState(false);
  const [credentials, setCredentials] = useState({ username: 'admin', password: 'admin123' });
  const [refreshing, setRefreshing] = useState(false);
  const [weatherTarget, setWeatherTarget] = useState(null);
  const contentRef = useRef(null);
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

  // Échap ferme le panneau de connexion.
  useEffect(() => {
    if (!showLogin) return undefined;
    const onKey = (e) => { if (e.key === 'Escape') setShowLogin(false); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [showLogin]);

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

  // Apparition douce du contenu a chaque changement d'onglet (GSAP).
  // Sur la vue d'ensemble, les panneaux se revelent au fil du scroll.
  useEffect(() => {
    if (!contentRef.current) return undefined;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return undefined;
    const ctx = gsap.context(() => {
      if (tab === 'overview') {
        gsap.utils.toArray('.panel, .ticker').forEach((el) => {
          gsap.fromTo(
            el,
            { y: 30, opacity: 0 },
            {
              y: 0, opacity: 1, duration: 0.9, ease: 'power3.out', clearProps: 'transform,opacity',
              scrollTrigger: { trigger: el, start: 'top 92%', once: true },
            },
          );
        });
      } else {
        gsap.fromTo(
          '.page-head, .split > *',
          { y: 26, opacity: 0 },
          {
            y: 0, opacity: 1,
            duration: 0.65, stagger: 0.07, ease: 'power3.out', clearProps: 'transform,opacity',
          },
        );
      }
    }, contentRef);
    refreshScroll();
    return () => ctx.revert();
  }, [tab]);

  const selectTab = (id) => {
    if (id === tab) {
      smoothScrollTo(0);
      return;
    }
    setTab(id);
    smoothScrollTo(0, { immediate: true, force: true });
  };

  const submitLogin = async (e) => {
    e.preventDefault();
    try {
      await login(credentials.username.trim(), credentials.password);
      setShowLogin(false);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
  };

  const openWeatherAdvice = (campaignId) => {
    setWeatherTarget(String(campaignId));
    selectTab('weather');
  };

  const upCount = store.health.filter((s) => s.status === 'UP').length;
  const activeNav = NAV.find((n) => n.id === tab) ?? NAV[0];
  const shared = { store, update, refreshAll, checkHealth, loadVolunteer, setTab: selectTab, openWeatherAdvice, weatherTarget, setWeatherTarget };

  return (
    <>
      <ScrollProgress />
      <ForestBackground />

      <div className="app">
        <header className="site-header">
          <div className="site-header-inner">
            <button type="button" className="brand" onClick={() => selectTab('overview')} title="Retour à la vue d’ensemble">
              <span className="brand-mark"><Icon name="leaf" size={24} /></span>
              <span className="brand-text">
                <strong>GreenCampus</strong>
                <span className="brand-sub">
                  {user ? `bonjour, ${user}` : 'plateforme de plantation'} <i>✦</i>
                </span>
              </span>
            </button>

            <div className="header-pills">
              <span className="hpill hpill-status" title="État des microservices via Eureka">
                <span className={`pulse ${upCount === 5 ? 'pulse-ok' : 'pulse-warn'}`} />
                <strong>{upCount} / 5 services actifs</strong>
                <span className="svc-dots" aria-hidden="true">
                  {Object.keys(SERVICES).map((key) => {
                    const up = store.health.find((h) => h.key === key)?.status === 'UP';
                    return <i key={key} className={`svc-dot ${up ? 'is-up' : 'is-down'}`} />;
                  })}
                </span>
              </span>

              <label className="hpill hpill-select">
                <Icon name="shield" size={14} />
                <select value={mode} onChange={(e) => setMode(e.target.value)} aria-label="Mode d’accès aux API">
                  <option value="gateway">API Gateway (/api)</option>
                  <option value="direct">Direct (8081–8085)</option>
                </select>
              </label>

              {mode === 'gateway' && (
                <input
                  className="hpill hpill-input"
                  value={gatewayUrl}
                  onChange={(e) => setGatewayUrl(e.target.value)}
                  aria-label="URL de la Gateway"
                  placeholder="http://localhost:8080/api"
                />
              )}

              {mode === 'gateway' && (
                user ? (
                  <button type="button" className="hpill hpill-user" onClick={() => setShowLogin((v) => !v)} title="Changer de compte">
                    <Icon name="shield" size={14} />
                    <span>{user}</span>
                    <Icon name="logout" size={13} />
                  </button>
                ) : (
                  <button type="button" className="hpill hpill-user" onClick={() => setShowLogin((v) => !v)}>
                    <Icon name="shield" size={14} />
                    <span>Connexion</span>
                  </button>
                )
              )}

              <button
                type="button"
                className={`hpill hpill-btn ${refreshing ? 'is-busy' : ''}`}
                onClick={refreshAll}
                disabled={refreshing}
                title="Actualiser les données"
              >
                <Icon name="refresh" size={15} />
                <span>{refreshing ? '…' : 'Actualiser'}</span>
              </button>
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
                  <button type="submit" className="btn btn-primary btn-sm"><Icon name="shield" size={14} />Se connecter</button>
                </div>
                <p className="muted small">Comptes : admin / admin123 · organisateur / organisateur123 · benevole / benevole123</p>
                {user && <button type="button" className="link-btn" onClick={() => { logout(); setShowLogin(false); }}>Se déconnecter</button>}
              </form>
            )}
          </div>
        </header>

        <main className="page" ref={contentRef}>
          {tab !== 'overview' && (
            <div className="page-head">
              <span className="page-kicker">{activeNav.group} <i>✦</i> GreenCampus</span>
              <h1>{activeNav.label}</h1>
              <p>Plateforme collaborative de campagnes de plantation <i>✦</i> {activeNav.tag}</p>
            </div>
          )}

          {tab === 'overview' && <Overview {...shared} />}
          {tab === 'sites' && <Sites {...shared} />}
          {tab === 'campaigns' && <Campaigns {...shared} />}
          {tab === 'volunteers' && <Volunteers {...shared} />}
          {tab === 'weather' && <Weather {...shared} />}
          {tab === 'rewards' && <Rewards {...shared} />}
        </main>

        <footer className="app-footer">
          <span className="footer-brand"><Icon name="leaf" size={15} /> GreenCampus <i>✦</i> Plantons ensemble, un campus à la fois <i>✦</i> Spring Boot · Kafka · Eureka</span>
          <Badge status={mode === 'gateway' ? 'UP' : 'OPEN'} label={mode === 'gateway' ? 'Via API Gateway' : 'Accès direct'} />
        </footer>

        <nav className="dock" aria-label="Navigation principale">
          {NAV.map((item) => (
            <button
              key={item.id}
              type="button"
              className={`dock-item ${tab === item.id ? 'active' : ''}`}
              onClick={() => selectTab(item.id)}
              aria-current={tab === item.id ? 'page' : undefined}
            >
              <Icon name={item.icon} size={18} />
              <span>{item.dock}</span>
            </button>
          ))}
        </nav>
      </div>
    </>
  );
}
