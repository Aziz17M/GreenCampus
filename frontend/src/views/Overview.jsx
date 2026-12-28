import { SERVICES, useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Badge, Button, Card, CardTitle, StatCard } from '../components/ui.jsx';

const STEPS = [
  { icon: 'pin', title: 'Préparer les sites', text: 'Consulter les terrains disponibles, en créer un ou fermer un site.', tab: 'sites', action: 'Ouvrir les sites' },
  { icon: 'cloud', title: 'Choisir le bon moment', text: 'Tester une date et vérifier le conseil saisonnier avant de planter.', tab: 'weather', action: 'Voir la météo' },
  { icon: 'tree', title: 'Lancer une campagne', text: 'Créer une campagne sur un site disponible et enregistrer les arbres plantés.', tab: 'campaigns', action: 'Créer une campagne' },
  { icon: 'users', title: 'Mobiliser les bénévoles', text: 'Créer un compte bénévole, l’inscrire à une campagne ou annuler une inscription.', tab: 'volunteers', action: 'Gérer les bénévoles' },
  { icon: 'trophy', title: 'Suivre les récompenses', text: 'Les points et badges sont calculés depuis l’événement Kafka TreePlanted.', tab: 'rewards', action: 'Voir le classement' },
];

export default function Overview({ store, setTab }) {
  const { serviceUrl } = useApi();
  const { health, sites, campaigns, leaderboard } = store;
  const availableSites = sites.filter((s) => s.status === 'AVAILABLE').length;
  const openCampaigns = campaigns.filter((c) => c.status === 'OPEN').length;
  const planted = campaigns.reduce((sum, c) => sum + Number(c.plantedTrees || 0), 0);
  const totalPoints = (Array.isArray(leaderboard) ? leaderboard : []).reduce(
    (sum, r) => sum + Number(r.points ?? r.totalPoints ?? 0), 0);

  return (
    <div className="stack">
      <div className="hero">
        <div className="hero-content">
          <span className="hero-eyebrow"><Icon name="spark" size={14} /> Écosystème GreenCampus</span>
          <h2>Chaque arbre planté compte.</h2>
          <p>Pilotez les sites, les campagnes, les bénévoles et la météo depuis une seule interface,
            connectée aux 5 microservices et à l’événement Kafka <code>tree-planted</code>.</p>
          <div className="hero-actions">
            <Button icon="tree" onClick={() => setTab('campaigns')}>Nouvelle campagne</Button>
            <Button variant="hero-ghost" icon="cloud" onClick={() => setTab('weather')}>Conseil météo</Button>
          </div>
        </div>
        <div className="hero-art" aria-hidden="true"><Icon name="tree" size={92} /></div>
      </div>

      <div className="stat-grid">
        <StatCard icon="pin" label="Sites disponibles" value={availableSites} detail={`${sites.length} site(s) au total`} tone="green" />
        <StatCard icon="calendar" label="Campagnes ouvertes" value={openCampaigns} detail={`${campaigns.length} campagne(s)`} tone="sky" />
        <StatCard icon="tree" label="Arbres plantés" value={planted} detail="Enregistrés par ms-campaign" tone="leaf" />
        <StatCard icon="trophy" label="Points distribués" value={totalPoints} detail="Calculés par ms-reward" tone="gold" />
      </div>

      <Card>
        <CardTitle icon="grid" title="État des microservices" subtitle="Chaque service est interrogé via le mode sélectionné (Gateway ou direct)." />
        <div className="health-grid">
          {Object.entries(SERVICES).map(([key, s]) => {
            const item = health.find((h) => h.key === key);
            const up = item?.status === 'UP';
            return (
              <div className={`health-card ${up ? 'health-up' : 'health-down'}`} key={key}>
                <div className="health-top">
                  <span className="health-icon"><Icon name={s.icon} size={18} /></span>
                  <Badge status={item?.status ?? 'DOWN'} />
                </div>
                <strong>{s.label}</strong>
                <span className="muted small">{item?.latency != null ? `${item.latency} ms` : '—'}</span>
                <span className="health-url">{serviceUrl(key, s.check)}</span>
              </div>
            );
          })}
        </div>
      </Card>

      <Card>
        <CardTitle icon="spark" title="Parcours de démonstration" subtitle="Suivez ces 5 étapes pour explorer toute la plateforme." />
        <div className="steps">
          {STEPS.map((step, i) => (
            <div className="step" key={step.tab}>
              <span className="step-number">{i + 1}</span>
              <span className="step-icon"><Icon name={step.icon} size={18} /></span>
              <div className="step-body">
                <strong>{step.title}</strong>
                <p className="muted">{step.text}</p>
              </div>
              <Button variant="ghost" size="sm" icon="arrow" onClick={() => setTab(step.tab)}>{step.action}</Button>
            </div>
          ))}
        </div>
      </Card>
    </div>
  );
}
