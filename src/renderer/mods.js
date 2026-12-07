// Seiten "Mods" und "Texture Packs"
(() => {
  const { $, t, h } = App;

  App.addI18n({
    de: {
      nav_mods: 'Mods', nav_packs: 'Texture Packs', find_mods: 'Mods suchen und installieren', search: 'Suchen', install: 'Installieren',
      installing: 'Installiere …', installed: 'Installiert: %f', enable: 'Aktivieren', disable: 'Deaktivieren', remove: 'Entfernen',
      import_pack: 'Pack importieren', curseforge_key: 'CurseForge-API-Schlüssel (optional)', no_mods: 'Noch keine Mods in diesem Profil.',
      no_packs: 'Keine Packs vorhanden.', vanilla_note: 'Mods brauchen Fabric, Forge oder NeoForge. Wähle unter „Versionen“ einen Loader.',
      disabled: 'deaktiviert', pack_format: 'Pack-Format', incompatible: 'Passt nicht zu dieser Minecraft-Version',
      'p_nometa': 'Keine Mod-Informationen gefunden', 'p_unreadable': 'Datei beschädigt', 'p_wrongloader': 'Falscher Mod-Loader',
      'p_mcversion': 'Passt nicht zu dieser Minecraft-Version', 'p_missing': 'Benötigt „%x“', 'p_breaks': 'Verträgt sich nicht mit „%x“',
      'p_duplicate': 'Mehrfach installiert', broken: 'Pack beschädigt', downloads: 'Downloads', imported: 'Importiert: %f',
    },
    en: {
      nav_mods: 'Mods', nav_packs: 'Texture Packs', find_mods: 'Find and install mods', search: 'Search', install: 'Install',
      installing: 'Installing …', installed: 'Installed: %f', enable: 'Enable', disable: 'Disable', remove: 'Remove',
      import_pack: 'Import pack', curseforge_key: 'CurseForge API key (optional)', no_mods: 'No mods in this profile yet.',
      no_packs: 'No packs yet.', vanilla_note: 'Mods need Fabric, Forge or NeoForge. Pick a loader under “Versions”.',
      disabled: 'disabled', pack_format: 'Pack format', incompatible: 'Does not match this Minecraft version',
      'p_nometa': 'No mod information found', 'p_unreadable': 'File is corrupt', 'p_wrongloader': 'Wrong mod loader',
      'p_mcversion': 'Does not match this Minecraft version', 'p_missing': 'Requires “%x”', 'p_breaks': 'Conflicts with “%x”',
      'p_duplicate': 'Installed more than once', broken: 'Pack is corrupt', downloads: 'downloads', imported: 'Imported: %f',
    },
  });

  const problemText = (p) => { const [k, x] = p.split(':'); return t('p_' + k).replace('%x', x || ''); };
  const btn = (label, fn) => h('button', { class: 'ghost', onclick: fn }, label);

  async function loadMods() {
    const r = await api.mods.list();
    const note = $('modsNote'), list = $('modList');
    list.textContent = '';
    note.classList.toggle('hidden', !(r.ok && r.vanilla));
    note.textContent = t('vanilla_note');
    if (!r.ok) { note.textContent = r.error; note.classList.remove('hidden'); return; }
    if (!r.mods.length) { list.append(h('div', { class: 'hint' }, t('no_mods'))); return; }
    for (const m of r.mods) {
      list.append(h('div', { class: 'item' + (m.problems.length ? ' bad' : '') + (m.enabled ? '' : ' off') },
        h('div', {}, h('b', {}, m.name || m.file), ' ', h('small', {}, [m.version, m.loader, m.enabled ? '' : t('disabled')].filter(Boolean).join(' · ')),
          h('br'), h('small', { class: 'mono' }, m.file),
          ...m.problems.map((p) => h('div', { class: 'problem' }, '⚠ ' + problemText(p)))),
        h('div', { class: 'row' },
          btn(m.enabled ? t('disable') : t('enable'), async () => { await api.mods.toggle(m.file); loadMods(); }),
          btn(t('remove'), async () => { await api.mods.remove(m.file); loadMods(); }))));
    }
  }

  async function searchMods() {
    const msg = $('modMsg'), hits = $('modHits');
    hits.textContent = ''; App.say(msg, '…');
    const r = await api.mods.search($('modSource').value, $('modQuery').value.trim());
    if (!r.ok) return App.say(msg, r.error, true);
    App.say(msg, '');
    for (const m of r.hits) {
      const b = h('button', { class: 'primary' }, t('install'));
      b.onclick = async () => {
        b.disabled = true; b.textContent = t('installing');
        const res = await api.mods.install($('modSource').value, m.id);
        b.disabled = false; b.textContent = t('install');
        App.say(msg, res.ok ? t('installed').replace('%f', res.files.join(', ')) : res.error, !res.ok);
        if (res.ok) loadMods();
      };
      hits.append(h('div', { class: 'item' },
        h('div', {}, h('b', {}, m.title), ' ', h('small', {}, `${m.author} · ${m.downloads.toLocaleString()} ${t('downloads')}`), h('br'), h('small', {}, m.description)), b));
    }
  }
  $('modSearch').onclick = searchMods;
  $('modQuery').onkeydown = (e) => { if (e.key === 'Enter') searchMods(); };

  async function loadPacks() {
    const r = await api.packs.list();
    const list = $('packList');
    list.textContent = '';
    if (!r.ok) return App.say($('packMsg'), r.error, true);
    if (!r.packs.length) list.append(h('div', { class: 'hint' }, t('no_packs')));
    for (const p of r.packs) {
      const icon = h('img', { class: 'packicon', alt: '' });
      if (p.icon) icon.src = p.icon;
      list.append(h('div', { class: 'item' + (p.enabled ? ' sel' : '') },
        h('div', { class: 'who' }, icon, h('div', {}, h('b', {}, p.file), h('br'), h('small', {}, p.broken ? t('broken') : p.description),
          h('br'), h('small', {}, p.format != null ? `${t('pack_format')} ${p.format}` : ''),
          !p.broken && !p.compatible ? h('div', { class: 'problem' }, '⚠ ' + t('incompatible')) : null)),
        h('div', { class: 'row' },
          p.broken ? null : btn(p.enabled ? t('disable') : t('enable'), async () => { await api.packs.toggle(p.file, !p.enabled); loadPacks(); }),
          btn(t('remove'), async () => { await api.packs.remove(p.file); loadPacks(); }))));
    }
  }

  $('importPack').onclick = async () => {
    const r = await api.packs.import();
    if (r.canceled) return;
    App.say($('packMsg'), r.ok ? t('imported').replace('%f', r.file) : r.error, !r.ok);
    if (r.ok) loadPacks();
  };

  App.pages.mods = { show: loadMods };
  App.pages.packs = { show: loadPacks };
})();
