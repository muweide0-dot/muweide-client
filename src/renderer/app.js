const { $, t, h } = App;

App.addI18n({
  de: {
    nav_home: 'Start', nav_accounts: 'Accounts', nav_versions: 'Versionen', nav_settings: 'Einstellungen',
    home_title: 'Willkommen bei MUWEIDE CLIENT', selected_version: 'Ausgewählte Version', play: 'Spielen', stop: 'Beenden',
    console: 'Konsole', no_account: 'Kein Account – bitte unter „Accounts“ hinzufügen', playing_as: 'Angemeldet',
    add_account: 'Account hinzufügen', browser_opened: 'Der Browser wurde geöffnet. Bitte dort bei Microsoft anmelden …',
    account_added: 'Account hinzugefügt', make_active: 'Aktiv setzen', remove: 'Entfernen', active: 'Aktiv', expired: 'Abgelaufen – neu hinzufügen',
    client_id: 'Microsoft-Client-ID', save: 'Speichern', saved: 'Gespeichert',
    client_id_help: 'Registriere kostenlos eine App im Azure-Portal (Entra ID → App-Registrierungen): Kontotyp „Nur persönliche Microsoft-Konten“, Plattform „Mobile und Desktop“ mit Weiterleitungs-URI http://localhost. Die Anwendungs-(Client-)ID trägst du hier ein. Für den Minecraft-Zugriff muss Microsoft die App freigeben (aka.ms/AppRegInfo).',
    loader: 'Mod-Loader', reload: 'Neu laden', loading: 'Lade Versionen …', released: 'Veröffentlicht',
    language: 'Sprache', theme: 'Theme', ram: 'RAM (MB)', fps_limit: 'FPS-Limit', width: 'Breite', height: 'Höhe',
    java_path: 'Java-Pfad (leer = automatisch)', jvm_args: 'JVM-Argumente', game_dir: 'Spielverzeichnis', choose: 'Wählen', animations: 'Animationen',
    crashed: 'Minecraft wurde unerwartet beendet (Code %c).', crash_report: 'Absturzbericht: %p',
  },
  en: {
    nav_home: 'Home', nav_accounts: 'Accounts', nav_versions: 'Versions', nav_settings: 'Settings',
    home_title: 'Welcome to MUWEIDE CLIENT', selected_version: 'Selected version', play: 'Play', stop: 'Stop',
    console: 'Console', no_account: 'No account – add one under “Accounts”', playing_as: 'Signed in',
    add_account: 'Add account', browser_opened: 'Your browser was opened. Please sign in to Microsoft there …',
    account_added: 'Account added', make_active: 'Set active', remove: 'Remove', active: 'Active', expired: 'Expired – add again',
    client_id: 'Microsoft client ID', save: 'Save', saved: 'Saved',
    client_id_help: 'Register a free app in the Azure portal (Entra ID → App registrations): account type “Personal Microsoft accounts only”, platform “Mobile and desktop” with redirect URI http://localhost. Enter the application (client) ID here. Microsoft must approve the app for Minecraft access (aka.ms/AppRegInfo).',
    loader: 'Mod loader', reload: 'Reload', loading: 'Loading versions …', released: 'Released',
    language: 'Language', theme: 'Theme', ram: 'RAM (MB)', fps_limit: 'FPS limit', width: 'Width', height: 'Height',
    java_path: 'Java path (empty = automatic)', jvm_args: 'JVM arguments', game_dir: 'Game directory', choose: 'Choose', animations: 'Animations',
    crashed: 'Minecraft exited unexpectedly (code %c).', crash_report: 'Crash report: %p',
  },
});

let accounts = [];
const activeAccount = () => accounts.find((a) => a.active);

// ---------- Start ----------
let phase = 'idle'; // idle | installing | running
const lines = [];

function renderHome() {
  const s = App.state.settings, acc = activeAccount();
  $('homeName').textContent = acc ? acc.name : '–';
  $('homeAccountHint').textContent = acc ? t('playing_as') : t('no_account');
  App.drawHead($('homeHead'), acc?.skinUrl);
  $('homeVersion').textContent = `${s.selectedVersion} · ${s.loader}`;
  $('play').textContent = phase === 'running' ? t('stop') : t('play');
  $('play').disabled = phase === 'installing';
}

$('play').onclick = async () => {
  if (phase === 'running') return api.game.stop();
  phase = 'installing';
  lines.length = 0; $('console').textContent = ''; $('crashBox').classList.add('hidden');
  $('bar').classList.remove('hidden'); $('barFill').style.width = '0%';
  renderHome();
  const r = await api.game.play();
  if (!r.ok) { phase = 'idle'; $('crashBox').textContent = r.error; $('crashBox').classList.remove('hidden'); $('bar').classList.add('hidden'); $('stage').textContent = ''; renderHome(); }
};

api.on('game:progress', (p) => {
  $('stage').textContent = p.stage;
  $('barFill').style.width = `${Math.round((p.done / Math.max(p.total, 1)) * 100)}%`;
  if (p.stage === 'Minecraft startet') { phase = 'running'; renderHome(); }
});
api.on('game:log', (line) => {
  lines.push(line); if (lines.length > 500) lines.shift();
  const c = $('console'); c.textContent = lines.join('\n'); c.scrollTop = c.scrollHeight;
});
api.on('game:exit', (r) => {
  phase = 'idle'; $('bar').classList.add('hidden'); $('stage').textContent = '';
  if (r.error || r.code !== 0) {
    const box = $('crashBox');
    box.textContent = r.error || t('crashed').replace('%c', r.code) + (r.crash ? ' ' + t('crash_report').replace('%p', r.crash) : '');
    box.classList.remove('hidden');
  }
  renderHome();
});

// ---------- Accounts ----------
async function loadAccounts() {
  accounts = await api.accounts.list();
  const list = $('accountList');
  list.textContent = '';
  for (const a of accounts) {
    const head = h('canvas', { width: 8, height: 8, class: 'head' });
    App.drawHead(head, a.skinUrl);
    list.append(h('div', { class: 'item' + (a.active ? ' sel' : '') },
      h('div', { class: 'who' }, head, h('div', {}, h('b', {}, a.name), h('br'), h('small', { class: 'mono' }, a.id),
        h('br'), h('small', {}, a.status === 'expired' ? t('expired') : a.active ? t('active') : ''))),
      h('div', { class: 'row' },
        a.active ? null : h('button', { class: 'ghost', onclick: async () => { await api.accounts.activate(a.id); loadAccounts(); } }, t('make_active')),
        h('button', { class: 'ghost', onclick: async () => { await api.accounts.remove(a.id); loadAccounts(); } }, t('remove')))));
  }
  renderHome();
}

$('addAccount').onclick = async () => {
  const msg = $('accountMsg'), btn = $('addAccount');
  btn.disabled = true; App.say(msg, t('browser_opened'));
  const r = await api.accounts.login();
  btn.disabled = false;
  App.say(msg, r.ok ? t('account_added') : r.error, !r.ok);
  if (r.ok) loadAccounts();
};

$('saveClientId').onclick = async () => {
  const r = await App.saveSettings({ msClientId: $('setClientId').value.trim() });
  App.say($('clientIdMsg'), r.ok ? t('saved') : r.error, !r.ok);
};

// ---------- Versionen ----------
async function loadVersions() {
  const list = $('versionList'), err = $('versionsError');
  err.classList.add('hidden');
  list.textContent = t('loading');
  const res = await api.listVersions();
  if (!res.ok) { list.textContent = ''; err.textContent = res.error; err.classList.remove('hidden'); return; }
  list.textContent = '';
  for (const v of res.versions) {
    list.append(h('div', { class: 'item' + (v.id === App.state.settings.selectedVersion ? ' sel' : ''),
      onclick: async () => { if ((await App.saveSettings({ selectedVersion: v.id })).ok) loadVersions(); } },
    h('b', {}, v.id), h('small', {}, `${t('released')} ${v.releaseTime.slice(0, 10)}`)));
  }
}
$('reloadVersions').onclick = loadVersions;
$('setLoader').onchange = (e) => App.saveSettings({ loader: e.target.value });

// ---------- Einstellungen ----------
$('pickDir').onclick = async () => { const d = await api.pickDir(); if (d) $('setDir').value = d; };
$('saveSettings').onclick = async () => {
  const dir = $('setDir').value;
  const r = await App.saveSettings({
    language: $('setLanguage').value, theme: $('setTheme').value, ramMb: Number($('setRam').value), fpsLimit: Number($('setFps').value),
    width: Number($('setWidth').value), height: Number($('setHeight').value), javaPath: $('setJava').value.trim(),
    jvmArgs: $('setJvm').value.trim(), curseforgeKey: $('setCfKey').value.trim(), gameDir: dir === App.state.info.defaultGameDir ? '' : dir, animations: $('setAnim').checked, autoUpdate: $('setAutoUpdate').checked,
  });
  App.say($('settingsMsg'), r.ok ? t('saved') : r.error, !r.ok);
};

App.onRender.push(() => {
  const s = App.state.settings, info = App.state.info;
  $('setLanguage').value = s.language; $('setTheme').value = s.theme; $('setRam').value = s.ramMb; $('setFps').value = s.fpsLimit;
  $('setWidth').value = s.width; $('setHeight').value = s.height; $('setJava').value = s.javaPath; $('setJvm').value = s.jvmArgs;
  $('setDir').value = s.gameDir || info.defaultGameDir; $('setAnim').checked = s.animations; $('setAutoUpdate').checked = s.autoUpdate;
  $('setCfKey').value = s.curseforgeKey; $('setClientId').value = s.msClientId; $('setLoader').value = s.loader;
  renderHome();
});

App.pages.versions = { show: loadVersions };
App.pages.accounts = { show: loadAccounts };

document.querySelectorAll('.nav').forEach((n) => (n.onclick = () => App.show(n.dataset.page)));

(async () => {
  [App.state.settings, App.state.info] = await Promise.all([api.getSettings(), api.appInfo()]);
  App.render();
  loadAccounts();
  App.afterStart?.();
})();
