/* GreenCampus — interface simple pour les 5 microservices.
   Aucune dépendance externe : appels fetch directs ou via l'API Gateway. */

const SERVICES = {
  site:      { port: 8083, label: 'ms-site',      icon: '📍', check: '/sites' },
  campaign:  { port: 8082, label: 'ms-campaign',  icon: '🌳', check: '/campaigns' },
  volunteer: { port: 8081, label: 'ms-volunteer', icon: '🙋', check: '/volunteers/1' },
  weather:   { port: 8085, label: 'ms-weather',   icon: '🌤️', check: '/weather/best-months' },
  reward:    { port: 8084, label: 'ms-reward',    icon: '🏅', check: '/rewards/leaderboard' },
};

const $ = (id) => document.getElementById(id);
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) =>
  ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

/* Authentification JWT pour le mode Gateway (comptes de demonstration de la Gateway). */
let gatewayToken = sessionStorage.getItem('gc_jwt') || null;
let gatewayUser = sessionStorage.getItem('gc_user') || '';

function gatewayRoot() {
  return $('gateway-url').value.trim().replace(/\/+$/, '').replace(/\/api$/, '');
}

function syncAuthUi() {
  const gateway = $('mode').value === 'gateway';
  $('form-login').hidden = !gateway;
  $('login-status').textContent = gateway && gatewayToken ? `Connecté : ${gatewayUser}` : '';
}

async function gatewayLogin(username, password) {
  const response = await fetch(gatewayRoot() + '/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    gatewayToken = null;
    gatewayUser = '';
    sessionStorage.removeItem('gc_jwt');
    sessionStorage.removeItem('gc_user');
    syncAuthUi();
    throw new Error(`Connexion Gateway refusée (${response.status})`);
  }
  gatewayToken = data.accessToken;
  gatewayUser = data.username;
  sessionStorage.setItem('gc_jwt', gatewayToken);
  sessionStorage.setItem('gc_user', gatewayUser);
  syncAuthUi();
  toast(`Connecté à la Gateway : ${gatewayUser}`);
}

async function ensureGatewayAuth() {
  if (gatewayToken) { syncAuthUi(); return; }
  try {
    await gatewayLogin($('login-user').value.trim() || 'admin', $('login-pass').value || 'admin123');
  } catch (e) { fail(e); }
}

function apiUrl(service, path) {
  const mode = $('mode').value;
  const base = mode === 'gateway'
    ? $('gateway-url').value.trim().replace(/\/+$/, '')
    : `http://localhost:${SERVICES[service].port}`;
  return base + (path.startsWith('/') ? path : '/' + path);
}

async function api(service, path, options = {}) {
  const authHeader = $('mode').value === 'gateway' && gatewayToken
    ? { 'Authorization': `Bearer ${gatewayToken}` } : {};
  const init = {
    headers: { 'Accept': 'application/json', ...(options.body ? { 'Content-Type': 'application/json' } : {}),
      ...authHeader, ...options.headers },
    ...options,
  };
  if (init.body && typeof init.body !== 'string') init.body = JSON.stringify(init.body);
  let response;
  try {
    response = await fetch(apiUrl(service, path), init);
  } catch (e) {
    throw new Error(`${SERVICES[service].label} injoignable (${apiUrl(service, path)})`);
  }
  if (response.status === 204) return null;
  const text = await response.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { data = text; }
  if (response.status === 401 && $('mode').value === 'gateway') {
    gatewayToken = null;
    gatewayUser = '';
    sessionStorage.removeItem('gc_jwt');
    sessionStorage.removeItem('gc_user');
    syncAuthUi();
    throw new Error('Session Gateway expirée — reconnectez-vous');
  }
  if (!response.ok) {
    const detail = data && typeof data === 'object' ? (data.detail || data.title || JSON.stringify(data)) : data;
    throw new Error(`${response.status} — ${detail || response.statusText}`);
  }
  return data;
}

function toast(message, ok = true) {
  const div = document.createElement('div');
  div.className = `toast ${ok ? 'ok' : 'err'}`;
  div.textContent = message;
  $('toast-container').appendChild(div);
  setTimeout(() => div.remove(), 4500);
}

function fail(e) { toast(e.message || String(e), false); }

function badge(text, kind = '') {
  const k = kind || String(text).toLowerCase().replace(/[^a-z]/g, '');
  return `<span class="badge badge-${esc(k)}">${esc(text)}</span>`;
}

function levelBadge(level) {
  return badge(level, String(level).toLowerCase());
}

function renderList(containerId, html) {
  const c = $(containerId);
  c.innerHTML = html || '<p class="hint">Aucune donnée.</p>';
}

function formObject(form) {
  return Object.fromEntries(new FormData(form).entries());
}

/* ----------------------------- Vue d'ensemble ----------------------------- */
async function checkHealth() {
  const cards = await Promise.all(Object.entries(SERVICES).map(async ([key, s]) => {
    try {
      const r = await fetch(apiUrl(key, s.check));
      const up = r.status < 500;
      return `<div class="card">
        <div class="item-title">${s.icon} ${esc(s.label)}</div>
        <div class="item-meta">${up ? 'Répond' : 'Erreur ' + r.status} · ${esc(apiUrl(key, ''))}</div>
        <div style="margin-top:8px">${up ? badge('UP', 'ok') : badge('DOWN', 'down')}</div>
      </div>`;
    } catch {
      return `<div class="card">
        <div class="item-title">${s.icon} ${esc(s.label)}</div>
        <div class="item-meta">${esc(apiUrl(key, ''))}</div>
        <div style="margin-top:8px">${badge('DOWN', 'down')}</div>
      </div>`;
    }
  }));
  $('health-grid').innerHTML = cards.join('');
}

/* --------------------------------- Sites --------------------------------- */
let sitesAvailableOnly = false;

async function loadSites() {
  const path = sitesAvailableOnly ? '/sites?available=true' : '/sites';
  try {
    const sites = await api('site', path);
    renderList('sites-list', sites.map((s) => `
      <div class="item">
        <div class="item-main">
          <div class="item-title">#${esc(s.id)} ${esc(s.name)} ${badge(s.status)}</div>
          <div class="item-meta">Capacité : ${esc(s.capacity)} arbres · Surface : ${esc(s.areaSqm)} m² ·
            Sol : ${esc(s.soilType)} · GPS : ${esc(s.latitude)}, ${esc(s.longitude)}</div>
        </div>
        <div class="item-actions">
          <button class="btn btn-sm btn-ghost" data-site-status="${esc(s.id)}"
                  data-next="${s.status === 'AVAILABLE' ? 'CLOSED' : 'AVAILABLE'}">
            ${s.status === 'AVAILABLE' ? 'Fermer' : 'Ouvrir'}
          </button>
        </div>
      </div>`).join(''));
    fillSiteSelect(sites);
  } catch (e) { fail(e); }
}

function fillSiteSelect(sites) {
  const select = $('campaign-site-select');
  const previous = select.value;
  const available = sites.filter((s) => s.status === 'AVAILABLE');
  select.innerHTML = available.map((s) =>
    `<option value="${esc(s.id)}">#${esc(s.id)} ${esc(s.name)} (${esc(s.capacity)} arbres)</option>`).join('');
  if (previous && available.some((s) => String(s.id) === previous)) select.value = previous;
}

/* ------------------------------- Campagnes -------------------------------- */
async function loadCampaigns() {
  try {
    const campaigns = await api('campaign', '/campaigns');
    renderList('campaigns-list', campaigns.map((c) => `
      <div class="item">
        <div class="item-main">
          <div class="item-title">#${esc(c.id)} ${esc(c.title)} ${badge(c.status)}</div>
          <div class="item-meta">${esc(c.date)} · Site #${esc(c.siteId)} ·
            Objectif : ${esc(c.treeGoal)} arbres · Plantés : ${esc(c.plantedTrees)} ·
            Places : ${esc(c.maxPlaces)}</div>
        </div>
        <div class="item-actions">
          ${c.status === 'OPEN' ? `<button class="btn btn-sm btn-ghost" data-campaign-status="${esc(c.id)}" data-next="CLOSED">Clore</button>
            <button class="btn btn-sm btn-ghost" data-campaign-status="${esc(c.id)}" data-next="COMPLETED">Terminer</button>` : ''}
          <button class="btn btn-sm btn-ghost" data-campaign-advice="${esc(c.id)}">Conseil météo</button>
        </div>
      </div>`).join(''));
    const options = campaigns.map((c) =>
      `<option value="${esc(c.id)}">#${esc(c.id)} ${esc(c.title)} (${esc(c.status)})</option>`).join('');
    for (const id of ['planting-campaign-select', 'registration-campaign-select', 'advice-campaign-select']) {
      const prev = $(id).value;
      $(id).innerHTML = options;
      if (prev && campaigns.some((c) => String(c.id) === prev)) $(id).value = prev;
    }
  } catch (e) { fail(e); }
}

/* ------------------------------- Bénévoles -------------------------------- */
async function loadVolunteer(id) {
  const volunteer = await api('volunteer', `/volunteers/${id}`);
  $('volunteer-profile').innerHTML =
    `<strong>#${esc(volunteer.id)} ${esc(volunteer.firstName)} ${esc(volunteer.lastName)}</strong>
     <span class="item-meta"> · ${esc(volunteer.email)}</span>`;
  const registrations = await api('volunteer', `/volunteers/${id}/registrations`);
  renderList('registrations-list', registrations.map((r) => `
    <div class="item">
      <div class="item-main">
        <div class="item-title">Inscription #${esc(r.id)} · Campagne #${esc(r.campaignId)} ${badge(r.status)}</div>
        <div class="item-meta">Créée le ${esc(r.createdAt)}</div>
      </div>
      <div class="item-actions">
        ${r.status === 'ACTIVE' ? `<button class="btn btn-sm btn-danger" data-cancel-registration="${esc(r.id)}">Annuler</button>` : ''}
      </div>
    </div>`).join(''));
}

/* --------------------------------- Météo ---------------------------------- */
function adviceHtml(a) {
  if (!a) return '<p class="hint">Aucun conseil.</p>';
  const fromHistory = a.fromHistory ? '<p class="hint">Dernier conseil enregistré (ms-campaign indisponible)</p>' : '';
  return `<div class="advice-box ${esc(String(a.level).toLowerCase())}">
    <strong>${levelBadge(a.level)} ${esc(a.favorableRate)} % de jours favorables</strong>
    Risque principal : ${esc(a.mainRisk)} · Jours comparés : ${esc(a.basedOnDays)} · Date : ${esc(a.date)}
    ${fromHistory}
  </div>`;
}

async function loadWeatherOverview() {
  try {
    const months = await api('weather', '/weather/best-months');
    renderList('months-list', months.map((m) => `
      <div class="item">
        <div class="item-main">
          <div class="item-title">Mois ${esc(String(m.month).padStart(2, '0'))} — ${esc(m.favorableRate)} %</div>
          <div class="item-meta">${esc(m.favorableDays)} jours favorables sur ${esc(m.totalDays)}</div>
        </div>
      </div>`).join(''));
  } catch (e) { fail(e); }
  try {
    const rules = await api('weather', '/weather/rules');
    for (const [k, v] of Object.entries(rules)) {
      if ($(`form-rules`).elements[k]) $(`form-rules`).elements[k].value = v;
    }
  } catch (e) { fail(e); }
}

/* ------------------------------- Récompenses ------------------------------ */
async function loadRewards() {
  try {
    const board = await api('reward', '/rewards/leaderboard');
    const rows = Array.isArray(board) ? board : (board.leaderboard || board.entries || [board]);
    renderList('leaderboard-list', rows.map((r) => `
      <div class="item">
        <div class="item-main">
          <div class="item-title">Bénévole #${esc(r.volunteerId ?? r.id)} — ${esc(r.points ?? r.totalPoints ?? 0)} points</div>
        </div>
      </div>`).join(''));
  } catch (e) {
    renderList('leaderboard-list', `<p class="hint">ms-reward n'est pas encore lancé ou indisponible (${esc(e.message)}).</p>`);
  }
}

/* --------------------------------- Événements ----------------------------- */
function bindForms() {
  $('form-site').addEventListener('submit', async (e) => {
    e.preventDefault();
    try { await api('site', '/sites', { method: 'POST', body: formObject(e.target) });
      toast('Site créé'); e.target.reset(); loadSites(); } catch (err) { fail(err); }
  });

  $('form-campaign').addEventListener('submit', async (e) => {
    e.preventDefault();
    const body = formObject(e.target);
    body.siteId = Number(body.siteId);
    body.treeGoal = Number(body.treeGoal);
    body.maxPlaces = Number(body.maxPlaces);
    try { await api('campaign', '/campaigns', { method: 'POST', body });
      toast('Campagne créée'); loadCampaigns(); loadSites(); } catch (err) { fail(err); }
  });

  $('form-planting').addEventListener('submit', async (e) => {
    e.preventDefault();
    const body = formObject(e.target);
    body.campaignId = Number(body.campaignId);
    body.volunteerId = Number(body.volunteerId);
    body.treesPlanted = Number(body.treesPlanted);
    try {
      await api('campaign', `/campaigns/${body.campaignId}/plantings`, {
        method: 'POST', body: { volunteerId: body.volunteerId, treesPlanted: body.treesPlanted } });
      toast('Plantation enregistrée'); loadCampaigns();
    } catch (err) { fail(err); }
  });

  $('form-volunteer').addEventListener('submit', async (e) => {
    e.preventDefault();
    try { const v = await api('volunteer', '/volunteers', { method: 'POST', body: formObject(e.target) });
      toast(`Compte créé : #${v.id}`); $('form-volunteer-lookup').elements.volunteerId.value = v.id;
      await loadVolunteer(v.id); } catch (err) { fail(err); }
  });

  $('form-volunteer-lookup').addEventListener('submit', async (e) => {
    e.preventDefault();
    try { await loadVolunteer(e.target.elements.volunteerId.value); } catch (err) { fail(err); }
  });

  $('form-registration').addEventListener('submit', async (e) => {
    e.preventDefault();
    const vid = $('form-volunteer-lookup').elements.volunteerId.value;
    try {
      await api('volunteer', `/volunteers/${vid}/registrations`, {
        method: 'POST', body: { campaignId: Number(e.target.elements.campaignId.value) } });
      toast('Inscription créée'); await loadVolunteer(vid);
    } catch (err) { fail(err); }
  });

  $('form-advice-date').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const a = await api('weather', `/weather/advice?date=${encodeURIComponent(e.target.elements.date.value)}`);
      $('advice-date-result').innerHTML = adviceHtml(a);
    } catch (err) { fail(err); }
  });

  $('form-advice-campaign').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      const a = await api('weather', `/weather/campaigns/${e.target.elements.campaignId.value}/advice`);
      $('advice-campaign-result').innerHTML = adviceHtml(a);
    } catch (err) { fail(err); }
  });

  $('form-rules').addEventListener('submit', async (e) => {
    e.preventDefault();
    try { await api('weather', '/weather/rules', { method: 'PUT', body: formObject(e.target) });
      toast('Seuils mis à jour'); } catch (err) { fail(err); }
  });

  $('form-reward').addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = e.target.elements.volunteerId.value;
    try {
      const r = await api('reward', `/rewards/${id}`);
      const badges = await api('reward', `/badges/${id}`).catch(() => []);
      $('reward-result').innerHTML = `<div class="advice-box favorable">
        <strong>${esc(r.points ?? r.totalPoints ?? 0)} points</strong>
        Badges : ${Array.isArray(badges) && badges.length
          ? badges.map((b) => esc(b.name ?? b)).join(', ') : 'aucun'}
      </div>`;
    } catch (err) { fail(err); }
  });

  $('btn-health').addEventListener('click', checkHealth);
  $('btn-sites-refresh').addEventListener('click', loadSites);
  $('btn-sites-all').addEventListener('click', () => { sitesAvailableOnly = false; loadSites(); });
  $('btn-sites-available').addEventListener('click', () => { sitesAvailableOnly = true; loadSites(); });
  $('btn-campaigns-refresh').addEventListener('click', loadCampaigns);
  $('btn-volunteers-refresh').addEventListener('click', () => {
    loadVolunteer($('form-volunteer-lookup').elements.volunteerId.value).catch(fail);
  });
  $('btn-weather-refresh').addEventListener('click', loadWeatherOverview);
  $('btn-rewards-refresh').addEventListener('click', loadRewards);

  $('form-login').addEventListener('submit', async (e) => {
    e.preventDefault();
    try {
      await gatewayLogin($('login-user').value.trim(), $('login-pass').value);
      refreshAll();
    } catch (err) { fail(err); }
  });

  $('mode').addEventListener('change', async () => {
    const gateway = $('mode').value === 'gateway';
    $('gateway-url').hidden = !gateway;
    syncAuthUi();
    if (gateway) await ensureGatewayAuth();
    refreshAll();
  });

  document.addEventListener('click', async (e) => {
    const t = e.target;
    if (t.dataset.siteStatus) {
      try {
        await api('site', `/sites/${t.dataset.siteStatus}/status`, {
          method: 'PUT', body: { status: t.dataset.next } });
        toast('Statut du site mis à jour'); loadSites(); loadCampaigns();
      } catch (err) { fail(err); }
    } else if (t.dataset.campaignStatus) {
      try {
        await api('campaign', `/campaigns/${t.dataset.campaignStatus}/status`, {
          method: 'PUT', body: { status: t.dataset.next } });
        toast('Statut de la campagne mis à jour'); loadCampaigns();
      } catch (err) { fail(err); }
    } else if (t.dataset.campaignAdvice) {
      try {
        const a = await api('weather', `/weather/campaigns/${t.dataset.campaignAdvice}/advice`);
        $('advice-campaign-select').value = t.dataset.campaignAdvice;
        $('advice-campaign-result').innerHTML = adviceHtml(a);
        activateTab('weather');
      } catch (err) { fail(err); }
    } else if (t.dataset.cancelRegistration) {
      try {
        await api('volunteer', `/registrations/${t.dataset.cancelRegistration}`, { method: 'DELETE' });
        toast('Inscription annulée');
        await loadVolunteer($('form-volunteer-lookup').elements.volunteerId.value);
      } catch (err) { fail(err); }
    }
  });
}

function activateTab(name) {
  document.querySelectorAll('.tab').forEach((b) => b.classList.toggle('active', b.dataset.tab === name));
  document.querySelectorAll('.panel').forEach((p) => p.classList.toggle('active', p.id === `tab-${name}`));
}

function bindTabs() {
  document.querySelectorAll('.tab').forEach((b) => b.addEventListener('click', () => activateTab(b.dataset.tab)));
}

function refreshAll() {
  checkHealth();
  loadSites();
  loadCampaigns();
  loadWeatherOverview();
  loadRewards();
  const vid = $('form-volunteer-lookup').elements.volunteerId.value;
  if (vid) loadVolunteer(vid).catch(() => {});
}

bindTabs();
bindForms();
syncAuthUi();
if ($('mode').value === 'gateway') ensureGatewayAuth().then(refreshAll);
else refreshAll();
