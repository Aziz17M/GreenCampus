import { useEffect, useState } from 'react';
import { useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { AdviceBox, Button, Card, CardTitle, Empty, Field, FormGrid, ProgressBar } from '../components/ui.jsx';

const MONTHS = ['Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin', 'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre'];
const defaultDate = () => {
  const d = new Date();
  d.setDate(d.getDate() + 14);
  return d.toISOString().slice(0, 10);
};

export default function Weather({ store, refreshAll, weatherTarget, setWeatherTarget }) {
  const { api, toast } = useApi();
  const [date, setDate] = useState(defaultDate());
  const [dateAdvice, setDateAdvice] = useState(null);
  const [campaignId, setCampaignId] = useState('');
  const [campaignAdvice, setCampaignAdvice] = useState(null);
  const [rules, setRules] = useState({
    minTemperature: '', maxTemperature: '', maxRainMm: '', maxWindKmh: '',
  });

  useEffect(() => {
    if (store.rules) {
      setRules((prev) => ({
        minTemperature: store.rules.minTemperature ?? prev.minTemperature,
        maxTemperature: store.rules.maxTemperature ?? prev.maxTemperature,
        maxRainMm: store.rules.maxRainMm ?? prev.maxRainMm,
        maxWindKmh: store.rules.maxWindKmh ?? prev.maxWindKmh,
      }));
    }
  }, [store.rules]);

  useEffect(() => {
    if (!weatherTarget) return;
    setCampaignId(weatherTarget);
    api('weather', `/weather/campaigns/${weatherTarget}/advice`)
      .then(setCampaignAdvice)
      .catch((err) => toast(err.message, 'err'));
    setWeatherTarget(null);
  }, [weatherTarget, api, setWeatherTarget, toast]);

  const askDateAdvice = async (e) => {
    e.preventDefault();
    try {
      setDateAdvice(await api('weather', `/weather/advice?date=${encodeURIComponent(date)}`));
    } catch (err) { toast(err.message, 'err'); }
  };

  const askCampaignAdvice = async (e) => {
    e.preventDefault();
    try {
      setCampaignAdvice(await api('weather', `/weather/campaigns/${campaignId}/advice`));
    } catch (err) { toast(err.message, 'err'); }
  };

  const saveRules = async (e) => {
    e.preventDefault();
    try {
      await api('weather', '/weather/rules', {
        method: 'PUT',
        body: {
          minTemperature: Number(rules.minTemperature),
          maxTemperature: Number(rules.maxTemperature),
          maxRainMm: Number(rules.maxRainMm),
          maxWindKmh: Number(rules.maxWindKmh),
        },
      });
      toast('Seuils météo mis à jour');
      refreshAll();
    } catch (err) { toast(err.message, 'err'); }
  };

  const months = [...store.months].sort((a, b) => a.month - b.month);

  return (
    <div className="split">
      <div className="stack">
        <Card>
          <CardTitle icon="cloud" title="Conseil pour une date" subtitle="Analyse les 7 jours autour de la date (ms-weather · :8085)" />
          <form onSubmit={askDateAdvice} className="form inline-form">
            <Field label="Date de plantation"><input type="date" value={date} onChange={(e) => setDate(e.target.value)} required /></Field>
            <Button type="submit" icon="spark">Analyser</Button>
          </form>
          <AdviceBox advice={dateAdvice} />
        </Card>

        <Card>
          <CardTitle icon="calendar" title="Conseil pour une campagne" />
          <form onSubmit={askCampaignAdvice} className="form inline-form">
            <Field label="Campagne">
              <select value={campaignId} onChange={(e) => setCampaignId(e.target.value)} required>
                <option value="">— Choisir une campagne —</option>
                {store.campaigns.map((c) => <option key={c.id} value={c.id}>#{c.id} {c.title}</option>)}
              </select>
            </Field>
            <Button type="submit" variant="ghost" icon="spark">Vérifier</Button>
          </form>
          <AdviceBox advice={campaignAdvice} />
        </Card>

        <Card>
          <CardTitle icon="refresh" title="Seuils météo" subtitle="Paramètres d’évaluation du niveau de risque." />
          <form onSubmit={saveRules} className="form">
            <FormGrid>
              <Field label="Temp. min (°C)"><input type="number" step="any" value={rules.minTemperature} onChange={(e) => setRules((r) => ({ ...r, minTemperature: e.target.value }))} required /></Field>
              <Field label="Temp. max (°C)"><input type="number" step="any" value={rules.maxTemperature} onChange={(e) => setRules((r) => ({ ...r, maxTemperature: e.target.value }))} required /></Field>
              <Field label="Pluie max (mm)"><input type="number" step="any" min="0" value={rules.maxRainMm} onChange={(e) => setRules((r) => ({ ...r, maxRainMm: e.target.value }))} required /></Field>
              <Field label="Vent max (km/h)"><input type="number" step="any" min="0" value={rules.maxWindKmh} onChange={(e) => setRules((r) => ({ ...r, maxWindKmh: e.target.value }))} required /></Field>
            </FormGrid>
            <Button type="submit" variant="ghost" icon="check">Enregistrer les seuils</Button>
          </form>
        </Card>
      </div>

      <Card>
        <CardTitle icon="spark" title="Meilleurs mois pour planter" subtitle="Taux de jours favorables calculés sur l’historique météo." />
        {months.length === 0 ? (
          <Empty icon="cloud" title="Historique indisponible" />
        ) : (
          <div className="item-list">
            {months.map((m) => (
              <div className="month-row" key={m.month}>
                <span className="month-name">{MONTHS[m.month - 1] ?? `Mois ${m.month}`}</span>
                <ProgressBar value={m.favorableRate} max={100} tone={m.favorableRate >= 60 ? 'green' : m.favorableRate >= 35 ? 'amber' : 'red'} />
                <span className="month-rate">{m.favorableRate} %</span>
                <span className="muted small">{m.favorableDays}/{m.totalDays} j</span>
              </div>
            ))}
          </div>
        )}
      </Card>
    </div>
  );
}
