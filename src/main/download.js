const fs = require('fs');
const path = require('path');
const crypto = require('crypto');

class DownloadError extends Error {}
const sha1 = (buf) => crypto.createHash('sha1').update(buf).digest('hex');

// Lädt url nach dest. Vorhandene Dateien mit passender Prüfsumme werden übersprungen. Gibt true zurück, wenn geladen wurde.
async function download(url, dest, { sha1: want, fetch = globalThis.fetch, retries = 3 } = {}) {
  if (!url) { // vom Forge-Installer selbst erzeugte Datei: nur prüfen, dass sie da ist
    if (fs.existsSync(dest)) return false;
    throw new DownloadError(`Datei fehlt: ${path.basename(dest)}`);
  }
  if (fs.existsSync(dest)) {
    const have = fs.readFileSync(dest);
    if (want ? sha1(have) === want : have.length > 0) return false;
  }
  let last;
  for (let i = 0; i < retries; i++) {
    try {
      const res = await fetch(url);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const buf = Buffer.from(await res.arrayBuffer());
      if (want && sha1(buf) !== want) throw new Error('Prüfsumme stimmt nicht');
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.writeFileSync(dest + '.part', buf);
      fs.renameSync(dest + '.part', dest);
      return true;
    } catch (e) { last = e; }
  }
  throw new DownloadError(`Download fehlgeschlagen: ${path.basename(dest)} (${last.message})`);
}

async function getJson(url, fetch = globalThis.fetch) {
  let res;
  try { res = await fetch(url); } catch { throw new DownloadError('Keine Verbindung. Bitte Internet prüfen.'); }
  if (!res.ok) throw new DownloadError(`Server antwortet mit Fehler ${res.status} (${new URL(url).host}).`);
  try { return await res.json(); } catch { throw new DownloadError(`Unlesbare Antwort von ${new URL(url).host}.`); }
}

// Führt fn für alle Elemente mit höchstens `limit` gleichzeitigen Aufrufen aus.
async function pool(items, limit, fn) {
  let i = 0;
  await Promise.all(Array.from({ length: Math.min(limit, items.length) }, async () => {
    while (i < items.length) await fn(items[i++]);
  }));
}

module.exports = { download, getJson, pool, sha1, DownloadError };
