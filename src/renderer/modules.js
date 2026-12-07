// Seite "Module": Kategorien, Suche, Schalter und Einstellungen pro Modul
(() => {
  const { $, t, h } = App;
  const names = {
    de: { cps: 'CPS-Anzeige', reach: 'Reichweiten-Anzeige', combo: 'Combo-Zähler', hitsound: 'Treffer-Sound', hitparticles: 'Treffer-Partikel',
      fps: 'FPS-Anzeige', ping: 'Ping-Anzeige', keystrokes: 'Tastenanzeige', armor: 'Rüstungsstatus', potions: 'Trankeffekte', coords: 'Koordinaten',
      direction: 'Blickrichtung', clock: 'Uhr', crosshair: 'Eigenes Fadenkreuz', damagetint: 'Schadens-Tönung', memory: 'Speicheranzeige', perfmon: 'Leistungsmonitor' },
    en: { cps: 'CPS counter', reach: 'Reach display', combo: 'Combo counter', hitsound: 'Hit sound', hitparticles: 'Hit particles',
      fps: 'FPS counter', ping: 'Ping display', keystrokes: 'Keystrokes', armor: 'Armor status', potions: 'Potion effects', coords: 'Coordinates',
      direction: 'Direction HUD', clock: 'Clock', crosshair: 'Custom crosshair', damagetint: 'Damage tint', memory: 'Memory display', perfmon: 'Performance monitor' },
  };
  const labels = {
    de: { x: 'X-Position', y: 'Y-Position', color: 'Farbe', shadow: 'Schatten', showRight: 'Rechte Maustaste zeigen', resetSeconds: 'Zurücksetzen nach (s)', sound: 'Sound', volume: 'Lautstärke',
      type: 'Art', amount: 'Anzahl', showMouse: 'Maustasten zeigen', showDurability: 'Haltbarkeit zeigen', decimals: 'Nachkommastellen', format24h: '24-Stunden-Format',
      size: 'Größe', gap: 'Abstand', thickness: 'Dicke', dot: 'Punkt in der Mitte', strength: 'Stärke (%)' },
    en: { x: 'X position', y: 'Y position', color: 'Color', shadow: 'Shadow', showRight: 'Show right click', resetSeconds: 'Reset after (s)', sound: 'Sound', volume: 'Volume',
      type: 'Type', amount: 'Amount', showMouse: 'Show mouse buttons', showDurability: 'Show durability', decimals: 'Decimals', format24h: '24-hour format',
      size: 'Size', gap: 'Gap', thickness: 'Thickness', dot: 'Center dot', strength: 'Strength (%)' },
  };
  const cats = { de: { combat: 'Combat', hud: 'HUD', visuals: 'Visuals', performance: 'Performance' }, en: { combat: 'Combat', hud: 'HUD', visuals: 'Visuals', performance: 'Performance' } };
  const notImpl = { de: 'Noch nicht umgesetzt: Hit-Farbe, Motion Blur, Nametags, FPS-Optimierungen. Für schnellere FPS empfehlen wir die Mods Sodium und Lithium (Seite Mods).',
    en: 'Not implemented yet: hit color, motion blur, nametags, FPS optimizations. For better FPS we recommend the Sodium and Lithium mods (Mods page).' };

  App.addI18n({
    de: { nav_modules: 'Module', filter_modules: 'Module suchen …', reset: 'Zurücksetzen', ingame_note: 'Die Module laufen im Spiel mit Fabric auf Minecraft 1.21.x. Menü im Spiel: Rechts-Shift.' },
    en: { nav_modules: 'Modules', filter_modules: 'Search modules …', reset: 'Reset', ingame_note: 'Modules run in-game with Fabric on Minecraft 1.21.x. In-game menu: Right Shift.' },
  });

  let data, cat = 'combat';
  const lang = () => App.state.settings.language;

  async function save(patch) {
    const r = await api.modules.update(patch);
    if (r.ok) { data.values = r.modules; draw(); }
  }

  function control(id, key, spec, value) {
    const set = (v) => save({ [id]: { [key]: v } });
    if (spec.type === 'bool') return h('input', { type: 'checkbox', checked: value, onchange: (e) => set(e.target.checked) });
    if (spec.type === 'enum') {
      const sel = h('select', { onchange: (e) => set(e.target.value) }, spec.options.map((o) => h('option', { value: o }, o)));
      sel.value = value; return sel;
    }
    if (spec.type === 'color') return h('input', { type: 'color', value: value.toLowerCase(), onchange: (e) => set(e.target.value.toUpperCase()) });
    return h('input', { type: 'number', min: spec.min, max: spec.max, value, onchange: (e) => set(Number(e.target.value)) });
  }

  function draw() {
    const tabs = $('modTabs'), list = $('moduleList'), q = $('modFilter').value.trim().toLowerCase();
    tabs.textContent = ''; list.textContent = '';
    for (const c of data.categories) tabs.append(h('button', { class: 'tab' + (c === cat && !q ? ' active' : ''), onclick: () => { cat = c; $('modFilter').value = ''; draw(); } }, cats[lang()][c]));
    for (const def of data.defs.filter((d) => (q ? names[lang()][d.id].toLowerCase().includes(q) : d.category === cat))) {
      const v = data.values[def.id];
      list.append(h('div', { class: 'item mod' + (v.enabled ? ' sel' : ''), style: 'cursor:default' },
        h('div', { class: 'modhead' },
          h('label', { class: 'switch' }, h('input', { type: 'checkbox', checked: v.enabled, onchange: (e) => save({ [def.id]: { enabled: e.target.checked } }) }), h('span', { class: 'slider' })),
          h('b', {}, names[lang()][def.id]),
          h('button', { class: 'ghost', onclick: async () => { const r = await api.modules.reset(def.id); if (r.ok) { data.values = r.modules; draw(); } } }, t('reset'))),
        h('div', { class: 'modsettings' }, Object.entries(def.settings).map(([k, spec]) =>
          h('label', { class: 'setting' }, labels[lang()][k], control(def.id, k, spec, v[k]))))));
    }
    $('notImpl').textContent = t('ingame_note') + ' ' + notImpl[lang()];
  }

  $('modFilter').oninput = () => draw();
  App.pages.modules = { show: async () => { data = (await api.modules.get()); draw(); } };
})();
