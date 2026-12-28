import { useState } from 'react';
import { useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Badge, Button, Card, CardTitle, Empty, Field, FormGrid, ProgressBar } from '../components/ui.jsx';

const INITIAL_FORM = {
  name: '',
  latitude: '36.8065',
  longitude: '10.1815',
  areaSqm: '5000',
  capacity: '1000',
  soilType: 'Limoneux',
};

export default function Sites({ store, update, refreshAll }) {
  const { api, toast } = useApi();
  const [form, setForm] = useState(INITIAL_FORM);
  const [filter, setFilter] = useState('all');
  const [busy, setBusy] = useState(false);

  const change = (e) => setForm((f) => ({ ...f, [e.target.name]: e.target.value }));
  const sites = store.sites;
  const visible = filter === 'available' ? sites.filter((s) => s.status === 'AVAILABLE') : sites;
  const reserved = (siteId) => store.campaigns
    .filter((c) => c.siteId === siteId && c.status === 'OPEN')
    .reduce((sum, c) => sum + Number(c.treeGoal || 0), 0);

  const createSite = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api('site', '/sites', {
        method: 'POST',
        body: {
          name: form.name.trim(),
          latitude: Number(form.latitude),
          longitude: Number(form.longitude),
          areaSqm: Number(form.areaSqm),
          capacity: Number(form.capacity),
          soilType: form.soilType.trim(),
        },
      });
      toast('Site créé avec succès');
      setForm(INITIAL_FORM);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
    finally { setBusy(false); }
  };

  const toggleStatus = async (site) => {
    const next = site.status === 'AVAILABLE' ? 'CLOSED' : 'AVAILABLE';
    try {
      await api('site', `/sites/${site.id}/status`, { method: 'PUT', body: { status: next } });
      toast(`Site « ${site.name} » ${next === 'AVAILABLE' ? 'réouvert' : 'fermé'}`);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
  };

  return (
    <div className="split">
      <Card>
        <CardTitle icon="plus" title="Ajouter un site" subtitle="Référentiel géré par ms-site (:8083)" />
        <form onSubmit={createSite} className="form">
          <Field label="Nom du site">
            <input name="name" value={form.name} onChange={change} required placeholder="Campus Central" />
          </Field>
          <FormGrid>
            <Field label="Latitude"><input name="latitude" type="number" step="any" value={form.latitude} onChange={change} required /></Field>
            <Field label="Longitude"><input name="longitude" type="number" step="any" value={form.longitude} onChange={change} required /></Field>
          </FormGrid>
          <FormGrid>
            <Field label="Surface (m²)"><input name="areaSqm" type="number" min="1" step="any" value={form.areaSqm} onChange={change} required /></Field>
            <Field label="Capacité (arbres)"><input name="capacity" type="number" min="1" value={form.capacity} onChange={change} required /></Field>
          </FormGrid>
          <Field label="Type de sol"><input name="soilType" value={form.soilType} onChange={change} required placeholder="Limoneux" /></Field>
          <Button type="submit" icon="plus" disabled={busy}>Créer le site</Button>
        </form>
      </Card>

      <Card>
        <CardTitle
          icon="pin"
          title={`Liste des sites (${visible.length})`}
          subtitle="La barre indique les arbres réservés par les campagnes ouvertes."
          actions={
            <div className="segmented">
              <button type="button" className={filter === 'all' ? 'active' : ''} onClick={() => setFilter('all')}>Tous</button>
              <button type="button" className={filter === 'available' ? 'active' : ''} onClick={() => setFilter('available')}>Disponibles</button>
            </div>
          }
        />
        {visible.length === 0 ? (
          <Empty icon="pin" title="Aucun site à afficher" description="Créez un site ou basculez sur « Tous »." />
        ) : (
          <div className="item-list">
            {visible.map((s) => {
              const used = reserved(s.id);
              return (
                <div className="item" key={s.id}>
                  <div className="item-main">
                    <div className="item-title">
                      <span className="item-id">#{s.id}</span> {s.name}
                      <Badge status={s.status} />
                    </div>
                    <div className="item-meta">
                      <Icon name="pin" size={13} /> {s.latitude}, {s.longitude} · Sol : {s.soilType} · {s.areaSqm} m²
                    </div>
                    <div className="progress-row">
                      <ProgressBar value={used} max={s.capacity} tone={s.status === 'AVAILABLE' ? 'green' : 'amber'} />
                      <span className="small muted">{used} / {s.capacity} arbres réservés</span>
                    </div>
                  </div>
                  <Button
                    variant={s.status === 'AVAILABLE' ? 'ghost' : 'primary'}
                    size="sm"
                    icon={s.status === 'AVAILABLE' ? 'x' : 'check'}
                    onClick={() => toggleStatus(s)}
                  >
                    {s.status === 'AVAILABLE' ? 'Fermer' : 'Ouvrir'}
                  </Button>
                </div>
              );
            })}
          </div>
        )}
      </Card>
    </div>
  );
}
