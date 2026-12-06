const T = {
  de: {
    nav_home: 'Start', nav_versions: 'Versionen', nav_settings: 'Einstellungen',
    home_title: 'Willkommen bei MUWEIDE CLIENT', selected_version: 'Ausgewählte Version', change_version: 'Version wechseln',
    game_dir: 'Spielverzeichnis', reload: 'Neu laden', language: 'Sprache', ram: 'RAM (MB)', choose: 'Wählen',
    animations: 'Animationen', save: 'Speichern', saved: 'Gespeichert', loading: 'Lade Versionen …', released: 'Veröffentlicht',
  },
  en: {
    nav_home: 'Home', nav_versions: 'Versions', nav_settings: 'Settings',
    home_title: 'Welcome to MUWEIDE CLIENT', selected_version: 'Selected version', change_version: 'Change version',
    game_dir: 'Game directory', reload: 'Reload', language: 'Language', ram: 'RAM (MB)', choose: 'Choose',
    animations: 'Animations', save: 'Save', saved: 'Saved', loading: 'Loading versions …', released: 'Released',
  },
};

const $ = (id) => document.getElementById(id);
let settings, info, lang = 'de';
const t = (k) => T[lang][k];

function applyI18n() {
  document.documentElement.lang = lang;
  document.querySelectorAll('[data-i18n]').forEach((el) => (el.textContent = t(el.dataset.i18n)));
}

function render() {
  lang = settings.language;
  document.body.classList.toggle('no-anim', !settings.animations);
  applyI18n();
  $('homeVersion').textContent = settings.selectedVersion;
  $('homeDir').textContent = settings.gameDir || info.defaultGameDir;
  $('setLanguage').value = settings.language;
  $('setRam').value = settings.ramMb;
  $('setDir').value = settings.gameDir || info.defaultGameDir;
  $('setAnim').checked = settings.animations;
  $('clientVersion').textContent = 'v' + info.version;
}

function show(page) {
  document.querySelectorAll('.page').forEach((p) => p.classList.toggle('hidden', p.id !== 'page-' + page));
  document.querySelectorAll('.nav').forEach((n) => n.classList.toggle('active', n.dataset.page === page));
  if (page === 'versions') loadVersions();
}

async function loadVersions() {
  const list = $('versionList'), err = $('versionsError');
  err.classList.add('hidden');
  list.textContent = t('loading');
  const res = await api.listVersions();
  if (!res.ok) { list.textContent = ''; err.textContent = res.error; err.classList.remove('hidden'); return; }
  list.textContent = '';
  for (const v of res.versions) {
    const row = document.createElement('div');
    row.className = 'item' + (v.id === settings.selectedVersion ? ' sel' : '');
    const name = document.createElement('b'); name.textContent = v.id;
    const date = document.createElement('small'); date.textContent = `${t('released')} ${v.releaseTime.slice(0, 10)}`;
    row.append(name, date);
    row.onclick = async () => {
      const r = await api.updateSettings({ selectedVersion: v.id });
      if (r.ok) { settings = r.settings; render(); loadVersions(); }
    };
    list.append(row);
  }
}

document.querySelectorAll('.nav').forEach((n) => (n.onclick = () => show(n.dataset.page)));
document.querySelectorAll('[data-go]').forEach((b) => (b.onclick = () => show(b.dataset.go)));
$('reloadVersions').onclick = loadVersions;

$('pickDir').onclick = async () => { const d = await api.pickDir(); if (d) $('setDir').value = d; };

$('saveSettings').onclick = async () => {
  const msg = $('settingsMsg');
  const dir = $('setDir').value;
  const res = await api.updateSettings({
    language: $('setLanguage').value,
    ramMb: Number($('setRam').value),
    gameDir: dir === info.defaultGameDir ? '' : dir,
    animations: $('setAnim').checked,
  });
  msg.className = 'msg' + (res.ok ? '' : ' err');
  if (res.ok) { settings = res.settings; render(); }
  msg.textContent = res.ok ? t('saved') : res.error;
};

(async () => {
  [settings, info] = await Promise.all([api.getSettings(), api.appInfo()]);
  render();
})();
