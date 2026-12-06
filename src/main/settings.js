const fs = require('fs');
const path = require('path');

const DEFAULTS = { language: 'de', ramMb: 4096, gameDir: '', animations: true, selectedVersion: '1.8.9' };

// Gibt { ok, error } zurück; unbekannte Schlüssel werden abgelehnt.
function validate(patch) {
  for (const [key, v] of Object.entries(patch)) {
    if (!(key in DEFAULTS)) return { ok: false, error: `Unbekannte Einstellung: ${key}` };
    if (key === 'language' && !['de', 'en'].includes(v)) return { ok: false, error: 'Sprache muss de oder en sein' };
    if (key === 'ramMb' && !(Number.isInteger(v) && v >= 1024 && v <= 32768))
      return { ok: false, error: 'RAM muss zwischen 1024 und 32768 MB liegen' };
    if (key === 'gameDir' && typeof v !== 'string') return { ok: false, error: 'Ungültiges Spielverzeichnis' };
    if (key === 'animations' && typeof v !== 'boolean') return { ok: false, error: 'Animationen: true oder false' };
    if (key === 'selectedVersion' && !(typeof v === 'string' && /^[\w.\-]{1,32}$/.test(v)))
      return { ok: false, error: 'Ungültige Version' };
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
