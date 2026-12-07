// Mod Manager: installierte Mods lesen, aktivieren/deaktivieren/entfernen, Probleme erkennen.
const fs = require('fs');
const path = require('path');
const { readZip } = require('./zip');

// ---- Versionsvergleich für Fabric-Abhängigkeiten ("depends": { "minecraft": ">=1.20 <1.21" }) ----
const parts = (v) => String(v).split('.').map((x) => (x === 'x' || x === '*' ? '*' : parseInt(x, 10) || 0));
function cmp(a, b) {
  for (let i = 0; i < Math.max(a.length, b.length); i++) { const x = a[i] ?? 0, y = b[i] ?? 0; if (x !== y) return x - y; }
  return 0;
}
function matchOne(op, ver, mc) {
  const p = parts(ver), c = parts(mc);
  if (p.includes('*')) return p.every((x, i) => x === '*' || x === c[i]);
  switch (op || '=') {
    case '>=': return cmp(c, p) >= 0;
    case '<=': return cmp(c, p) <= 0;
    case '>': return cmp(c, p) > 0;
    case '<': return cmp(c, p) < 0;
    case '~': return c[0] === p[0] && (p.length < 2 || c[1] === p[1]) && cmp(c, p) >= 0;
    case '^': return c[0] === p[0] && cmp(c, p) >= 0;
    default: return cmp(c, p) === 0;
  }
}
// spec: String oder Array (ODER). Innerhalb eines Strings gilt UND.
function mcMatches(spec, mc) {
  if (Array.isArray(spec)) return spec.some((s) => mcMatches(s, mc));
  const conds = [...String(spec).matchAll(/(>=|<=|>|<|=|~|\^)?\s*([\w.*]+)/g)];
  return conds.length === 0 || conds.every((m) => m[2] === '*' || matchOne(m[1], m[2], mc));
}

// ---- Metadaten aus der JAR lesen ----
function readMeta(buf) {
  const zip = readZip(buf);
  const text = (name) => { const b = zip.get(name); return b ? b.toString('utf8').replace(/^﻿/, '') : null; };

  const fab = text('fabric.mod.json');
  if (fab) {
    const m = JSON.parse(fab);
    return { loader: 'fabric', id: m.id, name: m.name || m.id, version: m.version || '?', depends: m.depends || {}, breaks: m.breaks || {},
      provides: m.provides || [] };
  }
  for (const [file, loader] of [['META-INF/neoforge.mods.toml', 'neoforge'], ['META-INF/mods.toml', 'forge']]) {
    const t = text(file);
    if (!t) continue;
    const id = /modId\s*=\s*"([^"]+)"/.exec(t)?.[1];
    if (!id) continue;
    const ver = /^\s*version\s*=\s*"([^"]+)"/m.exec(t)?.[1];
    return { loader, id, name: /displayName\s*=\s*"([^"]+)"/.exec(t)?.[1] || id, version: !ver || ver.startsWith('${') ? '?' : ver, depends: {}, breaks: {}, provides: [] };
  }
  const legacy = text('mcmod.info');
  if (legacy) {
    const m = [].concat(JSON.parse(legacy).modList || JSON.parse(legacy))[0];
    if (m?.modid) return { loader: 'forge', id: m.modid, name: m.name || m.modid, version: m.version || '?', depends: {}, breaks: {}, provides: [] };
  }
  return null;
}

const safeName = (n) => typeof n === 'string' && !/[\\/]/.test(n) && /\.jar(\.disabled)?$/.test(n);
const FABRIC_BUILTIN = ['minecraft', 'java', 'fabricloader', 'fabric-loader'];

// loader/mc: Einstellungen der aktuellen Instanz
function listMods(modsDir, { loader, mc }) {
  let files = [];
  try { files = fs.readdirSync(modsDir).filter(safeName).sort(); } catch { return []; }
  const mods = files.map((file) => {
    const m = { file, enabled: file.endsWith('.jar'), problems: [] };
    try {
      const meta = readMeta(fs.readFileSync(path.join(modsDir, file)));
      if (!meta) m.problems.push('nometa'); else Object.assign(m, meta);
    } catch { m.problems.push('unreadable'); }
    return m;
  });

  const active = mods.filter((m) => m.enabled && m.id);
  const provided = new Set(active.flatMap((m) => [m.id, ...(m.provides || [])]));
  for (const m of active) {
    if (m.loader !== loader) m.problems.push('wrongloader');
    if (m.loader === 'fabric' && m.depends.minecraft && !mcMatches(m.depends.minecraft, mc)) m.problems.push('mcversion');
    if (m.loader === 'fabric') {
      for (const dep of Object.keys(m.depends)) if (!FABRIC_BUILTIN.includes(dep) && !provided.has(dep)) m.problems.push(`missing:${dep}`);
      for (const b of Object.keys(m.breaks)) if (provided.has(b) && b !== m.id) m.problems.push(`breaks:${b}`);
    }
    if (active.filter((o) => o.id === m.id).length > 1) m.problems.push(`duplicate:${m.id}`);
  }
  return mods.map(({ depends, breaks, provides, ...rest }) => rest);
}

function toggleMod(modsDir, file) {
  if (!safeName(file)) throw new Error('Ungültiger Dateiname.');
  const from = path.join(modsDir, file);
  const to = file.endsWith('.disabled') ? from.slice(0, -'.disabled'.length) : from + '.disabled';
  if (fs.existsSync(to)) throw new Error('Es gibt schon eine Datei mit dem Zielnamen.');
  fs.renameSync(from, to);
}

function removeMod(modsDir, file) {
  if (!safeName(file)) throw new Error('Ungültiger Dateiname.');
  fs.unlinkSync(path.join(modsDir, file));
}

module.exports = { listMods, toggleMod, removeMod, readMeta, mcMatches, safeName };
