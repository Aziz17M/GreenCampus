import { useState } from 'react';
import { useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Badge, Button, Card, CardTitle, Empty, Field, FormGrid, ProgressBar } from '../components/ui.jsx';

const defaultDate = () => {
  const d = new Date();
  d.setDate(d.getDate() + 14);
  return d.toISOString().slice(0, 10);
};

export default function Campaigns({ store, refreshAll, setTab, openWeatherAdvice }) {
  const { api, toast } = useApi();
  const [campaignForm, setCampaignForm] = useState({
    title: '', date: defaultDate(), treeGoal: '100', maxPlaces: '20', siteId: '',
  });
  const [plantForm, setPlantForm] = useState({ campaignId: '', volunteerId: '1', treesPlanted: '20' });
  const [busy, setBusy] = useState(false);

  const availableSites = store.sites.filter((s) => s.status === 'AVAILABLE');
  const openCampaigns = store.campaigns.filter((c) => c.status === 'OPEN');
  const siteName = (id) => store.sites.find((s) => s.id === id)?.name ?? `Site #${id}`;

  const createCampaign = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const created = await api('campaign', '/campaigns', {
        method: 'POST',
        body: {
          title: campaignForm.title.trim(),
          date: campaignForm.date,
          treeGoal: Number(campaignForm.treeGoal),
          maxPlaces: Number(campaignForm.maxPlaces),
          siteId: Number(campaignForm.siteId),
        },
      });
      toast(`Campagne « ${created.title} » créée`);
      setCampaignForm((f) => ({ ...f, title: '' }));
      setPlantForm((f) => ({ ...f, campaignId: String(created.id) }));
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
    finally { setBusy(false); }
  };

  const recordPlanting = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api('campaign', `/campaigns/${plantForm.campaignId}/plantings`, {
        method: 'POST',
        body: { volunteerId: Number(plantForm.volunteerId), treesPlanted: Number(plantForm.treesPlanted) },
      });
      toast('Plantation enregistrée · événement TreePlanted publié');
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
    finally { setBusy(false); }
  };

  const changeStatus = async (campaign, status) => {
    try {
      await api('campaign', `/campaigns/${campaign.id}/status`, { method: 'PUT', body: { status } });
      toast(`Campagne ${status === 'CLOSED' ? 'close' : 'terminée'}`);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
  };

  return (
    <div className="split">
      <div className="stack">
        <Card>
          <CardTitle icon="plus" title="Créer une campagne" subtitle="Vérifie la capacité du site via ms-site" />
          <form onSubmit={createCampaign} className="form">
            <Field label="Titre"><input name="title" value={campaignForm.title} onChange={(e) => setCampaignForm((f) => ({ ...f, title: e.target.value }))} required placeholder="Plantation de printemps" /></Field>
            <Field label="Date"><input type="date" name="date" value={campaignForm.date} onChange={(e) => setCampaignForm((f) => ({ ...f, date: e.target.value }))} required /></Field>
            <FormGrid>
              <Field label="Objectif (arbres)"><input type="number" min="1" name="treeGoal" value={campaignForm.treeGoal} onChange={(e) => setCampaignForm((f) => ({ ...f, treeGoal: e.target.value }))} required /></Field>
              <Field label="Places max"><input type="number" min="1" name="maxPlaces" value={campaignForm.maxPlaces} onChange={(e) => setCampaignForm((f) => ({ ...f, maxPlaces: e.target.value }))} required /></Field>
            </FormGrid>
            <Field label="Site disponible">
              <select name="siteId" value={campaignForm.siteId} onChange={(e) => setCampaignForm((f) => ({ ...f, siteId: e.target.value }))} required>
                <option value="">— Choisir un site —</option>
                {availableSites.map((s) => <option key={s.id} value={s.id}>#{s.id} {s.name} ({s.capacity} arbres)</option>)}
              </select>
            </Field>
            <Button type="submit" icon="plus" disabled={busy || availableSites.length === 0}>Créer la campagne</Button>
          </form>
        </Card>

        <Card>
          <CardTitle icon="tree" title="Enregistrer une plantation" subtitle="Publie TreePlanted sur Kafka → ms-reward" />
          <form onSubmit={recordPlanting} className="form">
            <Field label="Campagne ouverte">
              <select name="campaignId" value={plantForm.campaignId} onChange={(e) => setPlantForm((f) => ({ ...f, campaignId: e.target.value }))} required>
                <option value="">— Choisir une campagne —</option>
                {openCampaigns.map((c) => <option key={c.id} value={c.id}>#{c.id} {c.title}</option>)}
              </select>
            </Field>
            <FormGrid>
              <Field label="Bénévole #"><input type="number" min="1" name="volunteerId" value={plantForm.volunteerId} onChange={(e) => setPlantForm((f) => ({ ...f, volunteerId: e.target.value }))} required /></Field>
              <Field label="Arbres plantés"><input type="number" min="1" name="treesPlanted" value={plantForm.treesPlanted} onChange={(e) => setPlantForm((f) => ({ ...f, treesPlanted: e.target.value }))} required /></Field>
            </FormGrid>
            <Button type="submit" icon="check" disabled={busy || openCampaigns.length === 0}>Enregistrer la plantation</Button>
            {!openCampaigns.length && <p className="muted small">Aucune campagne ouverte : créez-en une d’abord.</p>}
          </form>
        </Card>
      </div>

      <Card>
        <CardTitle icon="calendar" title={`Campagnes (${store.campaigns.length})`} subtitle="Suivi de l’objectif d’arbres et actions de clôture." />
        {store.campaigns.length === 0 ? (
          <Empty icon="tree" title="Aucune campagne" description="Créez votre première campagne depuis le formulaire." />
        ) : (
          <div className="item-list">
            {store.campaigns.map((c) => (
              <div className="item" key={c.id}>
                <div className="item-main">
                  <div className="item-title">
                    <span className="item-id">#{c.id}</span> {c.title} <Badge status={c.status} />
                  </div>
                  <div className="item-meta">
                    <Icon name="calendar" size={13} /> {c.date} · <Icon name="pin" size={13} /> {siteName(c.siteId)} · {c.maxPlaces} places
                  </div>
                  <div className="progress-row">
                    <ProgressBar value={c.plantedTrees} max={c.treeGoal} tone="leaf" />
                    <span className="small muted">{c.plantedTrees ?? 0} / {c.treeGoal} arbres</span>
                  </div>
                </div>
                <div className="item-actions">
                  {c.status === 'OPEN' && (
                    <>
                      <Button variant="ghost" size="sm" onClick={() => changeStatus(c, 'CLOSED')}>Clore</Button>
                      <Button variant="ghost" size="sm" onClick={() => changeStatus(c, 'COMPLETED')}>Terminer</Button>
                    </>
                  )}
                  <Button variant="soft" size="sm" icon="cloud" onClick={() => openWeatherAdvice(c.id)}>Conseil météo</Button>
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
