import { useEffect, useRef } from 'react';
import gsap from 'gsap';
import { SERVICES, useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Badge, Button, StatCard } from '../components/ui.jsx';
import { smoothScrollTo } from '../forest.jsx';

const STEPS = [
  { icon: 'pin', title: 'Préparer les sites', text: 'Consulter les terrains disponibles, en créer un ou fermer un site.', tab: 'sites' },
  { icon: 'cloud', title: 'Choisir le bon moment', text: 'Tester une date et vérifier le conseil saisonnier avant de planter.', tab: 'weather' },
  { icon: 'tree', title: 'Lancer une campagne', text: 'Créer une campagne sur un site disponible et enregistrer les arbres plantés.', tab: 'campaigns' },
  { icon: 'users', title: 'Mobiliser les bénévoles', text: 'Créer un compte bénévole, l’inscrire à une campagne ou annuler une inscription.', tab: 'volunteers' },
  { icon: 'trophy', title: 'Suivre les récompenses', text: 'Les points et badges sont calculés depuis l’événement Kafka TreePlanted.', tab: 'rewards' },
];

const TICKER = ['Forêt', 'Campagnes', 'Bénévoles', 'Sites', 'Canopée', 'Météo', 'Racines', 'Récompenses', 'Récolte', 'Saison'];

export default function Overview({ store, setTab }) {
  const { mode, serviceUrl } = useApi();
  const { health, sites, campaigns, leaderboard } = store;
  const heroRef = useRef(null);
  const tickerRef = useRef(null);
  const availableSites = sites.filter((s) => s.status === 'AVAILABLE').length;
  const openCampaigns = campaigns.filter((c) => c.status === 'OPEN').length;
  const planted = campaigns.reduce((sum, c) => sum + Number(c.plantedTrees || 0), 0);
  const totalPoints = (Array.isArray(leaderboard) ? leaderboard : []).reduce(
    (sum, r) => sum + Number(r.points ?? r.totalPoints ?? 0), 0);
  const upCount = health.filter((h) => h.status === 'UP').length;

  // Reveal cinématique du titre : lignes masquées qui remontent.
  useEffect(() => {
    if (!heroRef.current) return undefined;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return undefined;
    const ctx = gsap.context(() => {
      gsap.from('.hk-word', {
        yPercent: 115, opacity: 0, duration: 1.1, stagger: 0.12, ease: 'power4.out', delay: 0.15,
      });
      gsap.from('.hero-kicker, .hero-kuro-lead, .hero-actions > *, .hero-scroll-label, .hero-bubble', {
        y: 18, opacity: 0, duration: 0.8, stagger: 0.07, delay: 0.6, ease: 'power3.out',
      });
      gsap.fromTo('.hero-photo', { scale: 1.08 }, { scale: 1, duration: 1.8, ease: 'power3.out' });
    }, heroRef);
    return () => ctx.revert();
  }, []);

  return (
    <div className="stack">
      {/* ------------------------------ HERO ------------------------------ */}
      <section className="hero-kuro" ref={heroRef}>
        <div className="hero-photo" aria-hidden="true" />
        <div className="hero-kuro-shade" aria-hidden="true" />

        <div className="hero-kuro-copy">
          <span className="hero-kicker">Écosystème <i>✦</i> Forêt <i>✦</i> Données</span>
          <h2 className="hero-kuro-title">
            <span className="hk-line">
              <span className="hk-mask"><span className="hk-word hk-solid">Chaque arbre</span></span>
            </span>
            <span className="hk-line">
              <span className="hk-mask"><span className="hk-word hk-outline">planté,</span></span>
            </span>
            <span className="hk-line">
              <span className="hk-mask"><span className="hk-word hk-accent">compte.</span></span>
            </span>
          </h2>
          <p className="hero-kuro-lead">
            Du premier sillon à la canopée : suivez chaque site, chaque campagne et chaque bénévole
            comme on veille sur une forêt. Une plateforme pensée pour planter juste, au bon moment.
          </p>
          <div className="hero-actions">
            <Button icon="tree" onClick={() => setTab('campaigns')}>Nouvelle campagne</Button>
            <Button variant="hero-ghost" icon="cloud" onClick={() => setTab('weather')}>Conseil météo</Button>
          </div>
          <button
            type="button"
            className="hero-scroll-label"
            onClick={() => smoothScrollTo(tickerRef.current, { offset: 0 })}
          >
            <i>✦</i> Explorer la forêt
          </button>
        </div>

        <div className="hero-kuro-foot">
          <div className="hero-bubble">
            <span className="bubble-dot" />
            <span>Tout est en ligne <i>✦</i> {upCount} / 5 services</span>
          </div>
        </div>
      </section>

      {/* ------------------------------ TICKER ------------------------------ */}
      <div className="ticker" ref={tickerRef} aria-hidden="true">
        <div className="ticker-track">
          {[...TICKER, ...TICKER].map((label, i) => (
            <span className={`ticker-item ${i % 2 ? 'is-outline' : ''}`} key={`${label}-${i}`}>
              {label}
              <i className="ticker-star">✦</i>
            </span>
          ))}
        </div>
      </div>

      {/* ------------------------------ IMPACT ------------------------------ */}
      <section className="panel impact-panel">
        <div className="panel-head">
          <div>
            <span className="panel-kicker">Impact en direct <i>✦</i></span>
            <h3>La forêt en chiffres</h3>
          </div>
          <span className="panel-chip">ms-site <i>✦</i> ms-campaign <i>✦</i> ms-reward</span>
        </div>
        <div className="impact-grid">
          <StatCard icon="pin" label="Sites disponibles" value={availableSites} detail={`${sites.length} site(s) au total`} tone="green" />
          <StatCard icon="calendar" label="Campagnes ouvertes" value={openCampaigns} detail={`${campaigns.length} campagne(s)`} tone="sky" />
          <StatCard icon="tree" label="Arbres plantés" value={planted} detail="Enregistrés par ms-campaign" tone="leaf" />
          <StatCard icon="trophy" label="Points distribués" value={totalPoints} detail="Calculés par ms-reward" tone="gold" />
        </div>
      </section>

      {/* ------------------------------ SERVICES ------------------------------ */}
      <section className="panel services-panel">
        <div className="panel-head">
          <div>
            <span className="panel-kicker">Temps réel <i>✦</i> Eureka</span>
            <h3>État des microservices</h3>
            <p className="muted small">Chaque service est interrogé via le mode sélectionné (Gateway ou direct).</p>
          </div>
          <span className={`panel-chip ${upCount === 5 ? 'is-ok' : 'is-warn'}`}>
            {mode === 'gateway' ? 'Via API Gateway' : 'Accès direct'} <i>✦</i> {upCount}/5
          </span>
        </div>
        <div className="svc-list">
          {Object.entries(SERVICES).map(([key, s]) => {
            const item = health.find((h) => h.key === key);
            const up = item?.status === 'UP';
            return (
              <div className={`svc-row ${up ? 'is-up' : 'is-down'}`} key={key}>
                <span className="svc-icon"><Icon name={s.icon} size={18} /></span>
                <span className="svc-name">
                  <strong>{s.label}</strong>
                  <code>{serviceUrl(key, s.check)}</code>
                </span>
                <span className="svc-ms">{item?.latency != null ? `${item.latency} ms` : '—'}</span>
                <Badge status={item?.status ?? 'DOWN'} />
              </div>
            );
          })}
        </div>
      </section>

      {/* ------------------------------ PARCOURS ------------------------------ */}
      <section className="panel steps-panel">
        <div className="steps-intro">
          <span className="panel-kicker">Parcours <i>✦</i> 5 étapes</span>
          <h3>De la graine<br />à la <em>récompense.</em></h3>
          <p className="muted">Suivez ces 5 étapes pour explorer toute la plateforme, du terrain jusqu’au classement des bénévoles.</p>
        </div>
        <div className="steps-list">
          {STEPS.map((step, i) => (
            <button type="button" className="step-row" key={step.tab} onClick={() => setTab(step.tab)}>
              <span className="step-num">0{i + 1}</span>
              <span className="step-glyph"><Icon name={step.icon} size={20} /></span>
              <span className="step-copy">
                <strong>{step.title}</strong>
                <span className="muted">{step.text}</span>
              </span>
              <span className="step-go"><Icon name="arrow" size={18} /></span>
            </button>
          ))}
        </div>
      </section>
    </div>
  );
}
