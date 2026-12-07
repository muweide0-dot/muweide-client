// PvP-Module: Definitionen, Prüfung und Speicherung. Die Spiel-Mod liest dieselbe Datei (config/muweide.json).
// Es gibt bewusst nur Anzeige- und Komfortfunktionen, keine Combat-Automatisierung.
const fs = require('fs');
const path = require('path');

const B = (d) => ({ type: 'bool', default: d });
const I = (d, min, max) => ({ type: 'int', default: d, min, max });
const C = (d) => ({ type: 'color', default: d });
const E = (d, options) => ({ type: 'enum', default: d, options });
const hud = (x, y) => ({ x: I(x, 0, 4000), y: I(y, 0, 4000), color: C('#FFFFFF'), shadow: B(true) });

const MODULES = [
  // COMBAT
  { id: 'cps', category: 'combat', settings: { ...hud(4, 4), showRight: B(true) } },
  { id: 'reach', category: 'combat', settings: { ...hud(4, 16) } },
  { id: 'combo', category: 'combat', settings: { ...hud(4, 28), resetSeconds: I(3, 1, 10) } },
  { id: 'hitsound', category: 'combat', settings: { sound: E('ding', ['ding', 'click', 'bell']), volume: I(60, 0, 100) } },
  { id: 'hitparticles', category: 'combat', settings: { type: E('crit', ['crit', 'heart', 'flame']), amount: I(8, 1, 30) } },
  // HUD
  { id: 'fps', category: 'hud', settings: { ...hud(4, 40) } },
  { id: 'ping', category: 'hud', settings: { ...hud(4, 52) } },
  { id: 'keystrokes', category: 'hud', settings: { x: I(4, 0, 4000), y: I(80, 0, 4000), color: C('#8B35FF'), showMouse: B(true) } },
  { id: 'armor', category: 'hud', settings: { x: I(4, 0, 4000), y: I(180, 0, 4000), showDurability: B(true) } },
  { id: 'potions', category: 'hud', settings: { x: I(4, 0, 4000), y: I(240, 0, 4000), color: C('#FFFFFF') } },
  { id: 'coords', category: 'hud', settings: { ...hud(4, 64), decimals: I(0, 0, 3) } },
  { id: 'direction', category: 'hud', settings: { ...hud(4, 76) } },
  { id: 'clock', category: 'hud', settings: { ...hud(4, 88), format24h: B(true) } },
  // VISUALS
  { id: 'crosshair', category: 'visuals', settings: { color: C('#B56AFF'), size: I(5, 1, 20), gap: I(2, 0, 10), thickness: I(1, 1, 4), dot: B(false) } },
  { id: 'damagetint', category: 'visuals', settings: { color: C('#FF0000'), strength: I(35, 5, 80) } },
  // PERFORMANCE
  { id: 'memory', category: 'performance', settings: { ...hud(4, 100) } },
  { id: 'perfmon', category: 'performance', settings: { ...hud(4, 112) } },
];

// Offen ausgewiesen: bräuchte Eingriffe in den Spielcode (Mixins/Shader) und ist nicht gebaut.
const NOT_IMPLEMENTED = ['hitcolor', 'motionblur', 'nametags', 'fpsoptimizations'];

const CATEGORIES = ['combat', 'hud', 'visuals', 'performance'];
const defOf = (id) => MODULES.find((m) => m.id === id);

function checkValue(spec, v) {
  switch (spec.type) {
    case 'bool': return typeof v === 'boolean';
    case 'int': return Number.isInteger(v) && v >= spec.min && v <= spec.max;
    case 'color': return typeof v === 'string' && /^#[0-9a-fA-F]{6}$/.test(v);
    case 'enum': return spec.options.includes(v);
    default: return false;
  }
}

function defaults() {
  return Object.fromEntries(MODULES.map((m) => [m.id, {
    enabled: false, ...Object.fromEntries(Object.entries(m.settings).map(([k, s]) => [k, s.default])),
  }]));
}

// patch: { moduleId: { enabled?, setting? } } -> { ok } | { ok:false, error }
function validate(patch) {
  for (const [id, vals] of Object.entries(patch)) {
    const def = defOf(id);
    if (!def) return { ok: false, error: `Unbekanntes Modul: ${id}` };
    for (const [k, v] of Object.entries(vals)) {
      if (k === 'enabled') { if (typeof v !== 'boolean') return { ok: false, error: `${id}: enabled muss true oder false sein` }; continue; }
      if (!def.settings[k]) return { ok: false, error: `${id}: unbekannte Einstellung ${k}` };
      if (!checkValue(def.settings[k], v)) return { ok: false, error: `${id}.${k}: ungültiger Wert` };
    }
  }
  return { ok: true };
}

function createModuleStore(file) {
  let data = defaults();
  try {
    const saved = JSON.parse(fs.readFileSync(file, 'utf8'));
    for (const [id, vals] of Object.entries(saved)) {
      for (const [k, v] of Object.entries(vals || {})) if (validate({ [id]: { [k]: v } }).ok) data[id][k] = v; // Ungültiges fällt auf Standard zurück
    }
  } catch { /* erste Nutzung oder beschädigte Datei */ }

  const write = (target) => {
    fs.mkdirSync(path.dirname(target), { recursive: true });
    const tmp = target + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(data, null, 2));
    fs.renameSync(tmp, target);
  };
  return {
    get: () => JSON.parse(JSON.stringify(data)),
    update(patch) {
      const check = validate(patch);
      if (!check.ok) return check;
      for (const [id, vals] of Object.entries(patch)) Object.assign(data[id], vals);
      write(file);
      return { ok: true, modules: JSON.parse(JSON.stringify(data)) };
    },
    reset(id) { if (!defOf(id)) return { ok: false, error: 'Unbekanntes Modul' }; data[id] = defaults()[id]; write(file); return { ok: true, modules: this.get() }; },
    // Wird vor dem Start in den Spielordner geschrieben, die Spiel-Mod liest sie von dort
    exportTo(instanceDir) { write(path.join(instanceDir, 'config', 'muweide.json')); },
  };
}

module.exports = { MODULES, CATEGORIES, NOT_IMPLEMENTED, defaults, validate, createModuleStore };
