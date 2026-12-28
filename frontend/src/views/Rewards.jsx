import { useState } from 'react';
import { useApi } from '../api.jsx';
import Icon from '../components/Icon.jsx';
import { Button, Card, CardTitle, Empty, Field, ProgressBar } from '../components/ui.jsx';

export default function Rewards({ store, refreshAll }) {
  const { api, toast } = useApi();
  const [volunteerId, setVolunteerId] = useState('1');
  const [reward, setReward] = useState(null);
  const [badges, setBadges] = useState([]);
  const [busy, setBusy] = useState(false);

  const board = Array.isArray(store.leaderboard) ? store.leaderboard : [];
  const maxPoints = Math.max(1, ...board.map((r) => Number(r.points ?? r.totalPoints ?? 0)));

  const lookup = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const [r, b] = await Promise.all([
        api('reward', `/rewards/${volunteerId}`),
        api('reward', `/badges/${volunteerId}`).catch(() => []),
      ]);
      setReward(r);
      setBadges(Array.isArray(b) ? b : (Array.isArray(r?.badges) ? r.badges : []));
      refreshAll?.();
    } catch (err) { toast(err.message, 'err'); }
    finally { setBusy(false); }
  };

  return (
    <div className="split">
      <Card>
        <CardTitle icon="trophy" title="Points d’un bénévole" subtitle="Alimenté par l’événement Kafka TreePlanted (ms-reward · :8084)" />
        <form onSubmit={lookup} className="form inline-form">
          <Field label="Identifiant du bénévole"><input type="number" min="1" value={volunteerId} onChange={(e) => setVolunteerId(e.target.value)} required /></Field>
          <Button type="submit" icon="search" disabled={busy}>Consulter</Button>
        </form>
        {reward && (
          <div className="reward-card">
            <div className="reward-score">
              <span className="score-icon"><Icon name="medal" size={24} /></span>
              <div>
                <strong>{reward.points ?? reward.totalPoints ?? 0} points</strong>
                <span className="muted">{reward.totalTrees ?? 0} arbres plantés</span>
              </div>
            </div>
            <h4 className="subhead">Badges obtenus ({badges.length})</h4>
            {badges.length === 0 ? (
              <p className="muted small">Aucun badge pour l’instant — continuez à planter !</p>
            ) : (
              <div className="badge-list">
                {badges.map((b) => (
                  <span className="badge-chip" key={b.code ?? b.name}>
                    <Icon name="spark" size={14} /> {b.name ?? String(b)}
                  </span>
                ))}
              </div>
            )}
          </div>
        )}
      </Card>

      <Card>
        <CardTitle icon="medal" title="Classement des bénévoles" subtitle="Les points sont attribués à chaque arbre planté." />
        {board.length === 0 ? (
          <Empty icon="trophy" title="Classement vide" description="Enregistrez une plantation dans l’onglet Campagnes pour attribuer les premiers points." />
        ) : (
          <div className="item-list">
            {board.map((r, i) => {
              const points = Number(r.points ?? r.totalPoints ?? 0);
              return (
                <div className="item leaderboard-item" key={r.volunteerId ?? r.id ?? i}>
                  <span className={`rank rank-${i < 3 ? i + 1 : 'other'}`}>{i + 1}</span>
                  <div className="item-main">
                    <div className="item-title">Bénévole #{r.volunteerId ?? r.id}</div>
                    <div className="progress-row">
                      <ProgressBar value={points} max={maxPoints} tone="gold" />
                    </div>
                  </div>
                  <div className="points">{points} <span>pts</span></div>
                </div>
              );
            })}
          </div>
        )}
      </Card>
    </div>
  );
}
