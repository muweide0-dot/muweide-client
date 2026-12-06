const fs = require('fs');
const path = require('path');

const DEFAULTS = {
  language: 'de', ramMb: 4096, gameDir: '', animations: true, theme: 'purple',
  selectedVersion: '1.8.9', loader: 'vanilla',
  javaPath: '', jvmArgs: '', width: 1280, height: 720, fpsLimit: 120,
  msClientId: '', curseforgeKey: '', autoUpdate: true,
};

const int = (min, max) => (v) => Number.isInteger(v) && v >= min && v <= max;
const str = (re) => (v) => typeof v === 'string' && re.test(v);
const RULES = {
  language: [(v) => ['de', 'en'].includes(v), 'Sprache muss de oder en sein'],
  ramMb: [int(1024, 32768), 'RAM muss zwischen 1024 und 32768 MB liegen'],
  gameDir: [(v) => typeof v === 'string', 'Ungültiges Spielverzeichnis'],
  animations: [(v) => typeof v === 'boolean', 'Animationen: true oder false'],
  theme: [(v) => ['purple', 'blue', 'red'].includes(v), 'Unbekanntes Theme'],
  selectedVersion: [str(/^[\w.\-]{1,32}$/), 'Ungültige Version'],
  loader: [(v) => ['vanilla', 'fabric', 'forge', 'neoforge'].includes(v), 'Unbekannter Loader'],
  javaPath: [(v) => typeof v === 'string' && v.length < 500, 'Ungültiger Java-Pfad'],
  jvmArgs: [str(/^[^\r\n]{0,1000}$/), 'JVM-Argumente dürfen keine Zeilenumbrüche enthalten'],
  width: [int(320, 7680), 'Breite muss zwischen 320 und 7680 liegen'],
  height: [int(320, 4320), 'Höhe muss zwischen 320 und 4320 liegen'],
  fpsLimit: [int(10, 260), 'FPS-Limit muss zwischen 10 und 260 liegen'],
  msClientId: [str(/^([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})?$/i), 'Die Client-ID muss eine GUID sein'],
  curseforgeKey: [str(/^[\w$.\-]{0,200}$/), 'Ungültiger CurseForge-Schlüssel'],
  autoUpdate: [(v) => typeof v === 'boolean', 'Auto-Update: true oder false'],
};

// Gibt { ok, error } zurück; unbekannte Schlüssel werden abgelehnt.
function validate(patch) {
  for (const [key, v] of Object.entries(patch)) {
    const rule = RULES[key];
    if (!rule) return { ok: false, error: `Unbekannte Einstellung: ${key}` };
    if (!rule[0](v)) return { ok: false, error: rule[1] };
  }
  return { ok: true };
}

function createStore(file) {
  let data = { ...DEFAULTS };
  try {
    const saved = JSON.parse(fs.readFileSync(file, 'utf8'));
    // Kaputte oder veraltete Werte fallen auf den Standard zurück
    for (const [k, v] of Object.entries(saved)) if (validate({ [k]: v }).ok) data[k] = v;
  } catch { /* erste Nutzung oder beschädigte Datei: Standardwerte */ }

  return {
    get: () => ({ ...data }),
    update(patch) {
      const check = validate(patch);
      if (!check.ok) return check;
      data = { ...data, ...patch };
      fs.mkdirSync(path.dirname(file), { recursive: true });
      const tmp = file + '.tmp';
      fs.writeFileSync(tmp, JSON.stringify(data, null, 2));
      fs.renameSync(tmp, file); // atomar, damit ein Absturz die Datei nicht halb schreibt
      return { ok: true, settings: { ...data } };
    },
  };
}

module.exports = { createStore, validate, DEFAULTS };
