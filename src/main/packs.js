// Texture-Pack-Manager: Packs importieren, entfernen, (de)aktivieren (über options.txt), Vorschau und Pack-Version
const fs = require('fs');
const path = require('path');
const { readZip } = require('./zip');
const { createZip, createPng } = require('./zipwrite');

// pack_format, den die jeweilige Minecraft-Version erwartet
const PACK_FORMAT = { '1.8.9': 1, '1.12.2': 3, '1.16.5': 6, '1.20.1': 15, '1.21': 34, '1.21.1': 34, '1.21.2': 42, '1.21.3': 42, '1.21.4': 46 };
const DEFAULT_PACK = 'MUWEIDE-PvP-Default.zip';

const isLegacy = (mc) => { const m = /^1\.(\d+)/.exec(mc); return m ? Number(m[1]) < 13 : false; }; // bis 1.12.2 ohne "file/"-Präfix
const entryName = (file, mc) => (isLegacy(mc) ? file : `file/${file}`);
const safe = (n) => typeof n === 'string' && n.length > 0 && !/[\\/]/.test(n) && n !== '.' && n !== '..';

function flatten(desc) {
  if (typeof desc === 'string') return desc;
  if (Array.isArray(desc)) return desc.map(flatten).join('');
  if (desc && typeof desc === 'object') return (desc.text || '') + flatten(desc.extra || '');
  return '';
}
const stripFormat = (s) => s.replace(/§./g, '');

function readEnabled(instanceDir) {
  try {
    const line = fs.readFileSync(path.join(instanceDir, 'options.txt'), 'utf8').split(/\r?\n/).find((l) => l.startsWith('resourcePacks:'));
    const list = line && JSON.parse(line.slice('resourcePacks:'.length));
    return Array.isArray(list) ? list : [];
  } catch { return []; }
}

function writeEnabled(instanceDir, list) {
  const file = path.join(instanceDir, 'options.txt');
  let lines = [];
  try { lines = fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean); } catch { /* neue Datei */ }
  const value = `resourcePacks:${JSON.stringify(list)}`;
  const i = lines.findIndex((l) => l.startsWith('resourcePacks:'));
  if (i >= 0) lines[i] = value; else lines.push(value);
  fs.mkdirSync(instanceDir, { recursive: true });
  fs.writeFileSync(file, lines.join('\n') + '\n');
}

// Liest pack.mcmeta und pack.png aus ZIP oder Ordner
function readPackInfo(full) {
  let mcmeta, png;
  if (fs.statSync(full).isDirectory()) {
    mcmeta = fs.existsSync(path.join(full, 'pack.mcmeta')) ? fs.readFileSync(path.join(full, 'pack.mcmeta')) : null;
    png = fs.existsSync(path.join(full, 'pack.png')) ? fs.readFileSync(path.join(full, 'pack.png')) : null;
  } else {
    const zip = readZip(fs.readFileSync(full));
    mcmeta = zip.get('pack.mcmeta'); png = zip.get('pack.png');
  }
  if (!mcmeta) throw new Error('pack.mcmeta fehlt');
  const meta = JSON.parse(mcmeta.toString('utf8').replace(/^﻿/, '')).pack || {};
  return {
    format: meta.pack_format ?? null,
    description: stripFormat(flatten(meta.description)),
    icon: png && png.length < 300_000 ? `data:image/png;base64,${png.toString('base64')}` : '',
  };
}

function listPacks(packsDir, instanceDir, mc) {
  let names = [];
  try { names = fs.readdirSync(packsDir).filter((n) => safe(n) && (n.endsWith('.zip') || fs.statSync(path.join(packsDir, n)).isDirectory())).sort(); } catch { return []; }
  const enabled = readEnabled(instanceDir);
  const expected = PACK_FORMAT[mc] ?? null;
  return names.map((file) => {
    const p = { file, enabled: enabled.includes(entryName(file, mc)), expectedFormat: expected };
    try { Object.assign(p, readPackInfo(path.join(packsDir, file))); } catch { p.broken = true; }
    p.compatible = p.format == null || expected == null || p.format === expected;
    return p;
  });
}

function importPack(src, packsDir) {
  const name = path.basename(src).replace(/[^\w. ()\-]/g, '_');
  if (!name.toLowerCase().endsWith('.zip')) throw new Error('Bitte eine ZIP-Datei wählen.');
  readPackInfo(src); // wirft, wenn pack.mcmeta fehlt oder die Datei beschädigt ist
  const dest = path.join(packsDir, name);
  if (fs.existsSync(dest)) throw new Error('Ein Pack mit diesem Namen ist schon vorhanden.');
  fs.mkdirSync(packsDir, { recursive: true });
  fs.copyFileSync(src, dest);
  return name;
}

function togglePack(instanceDir, file, mc, enable) {
  if (!safe(file)) throw new Error('Ungültiger Dateiname.');
  const name = entryName(file, mc);
  const list = readEnabled(instanceDir).filter((x) => x !== name);
  if (enable) list.push(name); // später = höhere Priorität
  writeEnabled(instanceDir, list);
}

function removePack(packsDir, instanceDir, file, mc) {
  if (!safe(file)) throw new Error('Ungültiger Dateiname.');
  togglePack(instanceDir, file, mc, false);
  fs.rmSync(path.join(packsDir, file), { recursive: true, force: true });
}

// Eigenes Standard-Pack: transparentes Feuer-Overlay (weniger Sichtbehinderung im PvP), Textur-Pfade für alte und neue Versionen
function ensureDefaultPack(packsDir, mc) {
  const dest = path.join(packsDir, DEFAULT_PACK);
  const format = PACK_FORMAT[mc] ?? 46;
  if (fs.existsSync(dest)) return;
  const clear = createPng(16, 16, [0, 0, 0, 0]);
  const files = {
    'pack.mcmeta': Buffer.from(JSON.stringify({ pack: { pack_format: format, description: 'MUWEIDE PvP Default – freie Sicht bei Feuer' } })),
    'pack.png': createPng(64, 64, [0x8b, 0x35, 0xff, 255]),
    'assets/minecraft/textures/blocks/fire_layer_1.png': clear, // bis 1.12.2
    'assets/minecraft/textures/block/fire_layer_1.png': clear,  // ab 1.13
  };
  fs.mkdirSync(packsDir, { recursive: true });
  fs.writeFileSync(dest, createZip(files));
}

module.exports = { listPacks, importPack, togglePack, removePack, ensureDefaultPack, PACK_FORMAT, DEFAULT_PACK, entryName };
