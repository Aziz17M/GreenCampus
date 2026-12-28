import { useEffect, useState } from 'react';
import { useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Badge, Button, Card, CardTitle, Empty, Field, FormGrid } from '../components/ui.jsx';

const EMPTY_FORM = { firstName: '', lastName: '', email: '' };

export default function Volunteers({ store, update, refreshAll, loadVolunteer }) {
  const { api, toast } = useApi();
  const [form, setForm] = useState(EMPTY_FORM);
  const [lookupId, setLookupId] = useState(store.volunteerId || '1');
  const [registrationCampaign, setRegistrationCampaign] = useState('');
  const [busy, setBusy] = useState(false);

  const openCampaigns = store.campaigns.filter((c) => c.status === 'OPEN');
  const campaignTitle = (id) => {
    const c = store.campaigns.find((x) => x.id === id);
    return c ? `#${c.id} ${c.title}` : `Campagne #${id}`;
  };

  useEffect(() => {
    if (store.volunteerId && !store.volunteer) {
      loadVolunteer(store.volunteerId).catch(() => {});
    }
  }, []);

  const createVolunteer = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const created = await api('volunteer', '/volunteers', { method: 'POST', body: form });
      toast(`Compte créé : #${created.id} ${created.firstName}`);
      setForm(EMPTY_FORM);
      setLookupId(String(created.id));
      await loadVolunteer(created.id);
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
    finally { setBusy(false); }
  };

  const lookup = async (e) => {
    e.preventDefault();
    try {
      await loadVolunteer(lookupId);
    } catch (err) { toast(err.message, 'err'); }
  };

  const register = async (e) => {
    e.preventDefault();
    try {
      await api('volunteer', `/volunteers/${lookupId}/registrations`, {
        method: 'POST', body: { campaignId: Number(registrationCampaign) },
      });
      toast('Inscription enregistrée');
      await loadVolunteer(lookupId);
    } catch (err) { toast(err.message, 'err'); }
  };

  const cancelRegistration = async (id) => {
    try {
      await api('volunteer', `/registrations/${id}`, { method: 'DELETE' });
      toast('Inscription annulée');
      await loadVolunteer(lookupId);
    } catch (err) { toast(err.message, 'err'); }
  };

  return (
    <div className="split">
      <div className="stack">
        <Card>
          <CardTitle icon="plus" title="Créer un compte bénévole" subtitle="Géré par ms-volunteer (:8081)" />
          <form onSubmit={createVolunteer} className="form">
            <FormGrid>
              <Field label="Prénom"><input name="firstName" value={form.firstName} onChange={(e) => setForm((f) => ({ ...f, firstName: e.target.value }))} required placeholder="Amina" /></Field>
              <Field label="Nom"><input name="lastName" value={form.lastName} onChange={(e) => setForm((f) => ({ ...f, lastName: e.target.value }))} required placeholder="Ben Ali" /></Field>
            </FormGrid>
            <Field label="Email"><input type="email" name="email" value={form.email} onChange={(e) => setForm((f) => ({ ...f, email: e.target.value }))} required placeholder="amina@example.com" /></Field>
            <Button type="submit" icon="plus" disabled={busy}>Créer le compte</Button>
          </form>
        </Card>

        <Card>
          <CardTitle icon="search" title="Consulter un profil" />
          <form onSubmit={lookup} className="form inline-form">
            <Field label="Identifiant du bénévole"><input type="number" min="1" value={lookupId} onChange={(e) => setLookupId(e.target.value)} required /></Field>
            <Button type="submit" variant="ghost" icon="search">Charger</Button>
          </form>
          <hr />
          <form onSubmit={register} className="form">
            <Field label="Inscrire à une campagne ouverte">
              <select value={registrationCampaign} onChange={(e) => setRegistrationCampaign(e.target.value)} required>
                <option value="">— Choisir une campagne —</option>
                {openCampaigns.map((c) => <option key={c.id} value={c.id}>#{c.id} {c.title}</option>)}
              </select>
            </Field>
            <Button type="submit" icon="check" disabled={openCampaigns.length === 0}>S’inscrire</Button>
          </form>
        </Card>
      </div>

      <Card>
        <CardTitle icon="users" title="Profil & inscriptions" subtitle="Dernier bénévole consulté ou créé." />
        {!store.volunteer ? (
          <Empty icon="users" title="Aucun profil chargé" description="Créez un compte ou saisissez un identifiant pour afficher ses inscriptions." />
        ) : (
          <>
            <div className="profile-banner">
              <span className="avatar">{store.volunteer.firstName?.[0]}{store.volunteer.lastName?.[0]}</span>
              <div>
                <div className="item-title">#{store.volunteer.id} {store.volunteer.firstName} {store.volunteer.lastName}</div>
                <div className="item-meta">{store.volunteer.email}</div>
              </div>
              <Badge status="ACTIVE" label="Inscrit" />
            </div>
            <h4 className="subhead">Inscriptions ({store.registrations.length})</h4>
            {store.registrations.length === 0 ? (
              <Empty icon="calendar" title="Aucune inscription" description="Sélectionnez une campagne ouverte pour inscrire ce bénévole." />
            ) : (
              <div className="item-list">
                {store.registrations.map((r) => (
                  <div className="item" key={r.id}>
                    <div className="item-main">
                      <div className="item-title">Inscription #{r.id} · {campaignTitle(r.campaignId)} <Badge status={r.status} /></div>
                      <div className="item-meta">Créée le {String(r.createdAt ?? '').slice(0, 10)}</div>
                    </div>
                    {r.status === 'ACTIVE' && (
                      <Button variant="danger" size="sm" icon="x" onClick={() => cancelRegistration(r.id)}>Annuler</Button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </>
        )}
      </Card>
    </div>
  );
}
