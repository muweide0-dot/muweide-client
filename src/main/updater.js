// Update-System: signiertes Manifest (Ed25519) -> Installer laden -> SHA-256 prüfen -> erst dann installieren.
// Nichts wird ersetzt, bevor die Prüfung bestanden ist; ein fehlgeschlagenes Update lässt die alte Version unverändert.
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

class UpdateError extends Error {}

// Download-Quellen, denen vertraut wird (Installer müssen von hier kommen)
const ALLOWED_HOSTS = ['github.com', 'objects.githubusercontent.com', 'release-assets.githubusercontent.com'];

function parseVersion(v) {
  const m = /^(\d+)\.(\d+)\.(\d+)$/.exec(String(v));
  return m ? m.slice(1).map(Number) : null;
}
function isNewer(candidate, current) {
  const a = parseVersion(candidate), b = parseVersion(current);
  if (!a || !b) return false;
  for (let i = 0; i < 3; i++) if (a[i] !== b[i]) return a[i] > b[i];
  return false;
}

// publicKeyPem: Ed25519-Public-Key im PEM-Format. Leer = Updates sind nicht eingerichtet.
function verifyManifest(manifestBytes, signature, publicKeyPem) {
  if (!publicKeyPem) throw new UpdateError('Updates sind nicht eingerichtet (kein Schlüssel hinterlegt).');
  let ok = false;
  try { ok = crypto.verify(null, manifestBytes, publicKeyPem, signature); } catch { ok = false; }
  if (!ok) throw new UpdateError('Die Signatur des Updates ist ungültig. Das Update wird nicht installiert.');
  let m;
  try { m = JSON.parse(manifestBytes.toString('utf8')); } catch { throw new UpdateError('Das Update-Manifest ist unlesbar.'); }
  if (!parseVersion(m.version) || typeof m.url !== 'string' || !/^[0-9a-f]{64}$/.test(m.sha256 || '') || !Number.isInteger(m.size) || m.size <= 0)
    throw new UpdateError('Das Update-Manifest ist unvollständig.');
  const host = new URL(m.url).hostname;
  if (!m.url.startsWith('https://') || !ALLOWED_HOSTS.includes(host)) throw new UpdateError(`Download-Quelle nicht vertrauenswürdig: ${host}`);
  return m;
}

async function fetchBytes(fetch, url, what) {
  let res;
  try { res = await fetch(url); } catch { throw new UpdateError(`Keine Verbindung (${what}).`); }
  if (res.status === 404) throw new UpdateError('__none__');
  if (!res.ok) throw new UpdateError(`Server antwortet mit Fehler ${res.status} (${what}).`);
  return Buffer.from(await res.arrayBuffer());
}

// -> { available: false } | { available: true, manifest }
async function checkForUpdate({ fetch = globalThis.fetch, manifestUrl, publicKey, currentVersion }) {
  let manifestBytes, sig;
  try {
    manifestBytes = await fetchBytes(fetch, manifestUrl, 'Manifest');
    sig = await fetchBytes(fetch, manifestUrl + '.sig', 'Signatur');
  } catch (e) { if (e.message === '__none__') return { available: false }; throw e; }
  const manifest = verifyManifest(manifestBytes, sig, publicKey);
  return isNewer(manifest.version, currentVersion) ? { available: true, manifest } : { available: false };
}

// Lädt in einen Zwischenordner, prüft Größe und SHA-256, benennt erst danach um.
async function downloadUpdate({ fetch = globalThis.fetch, manifest, dir }) {
  const bytes = await fetchBytes(fetch, manifest.url, 'Installer').catch((e) => { throw new UpdateError(e.message === '__none__' ? 'Installer nicht gefunden.' : e.message); });
  if (bytes.length !== manifest.size) throw new UpdateError('Der Download ist unvollständig oder verändert (Größe stimmt nicht).');
  if (crypto.createHash('sha256').update(bytes).digest('hex') !== manifest.sha256) throw new UpdateError('Die Prüfsumme des Downloads stimmt nicht. Das Update wird verworfen.');
  fs.mkdirSync(dir, { recursive: true });
  const file = path.join(dir, `MUWEIDE-CLIENT-Setup-${manifest.version}.exe`);
  fs.writeFileSync(file + '.part', bytes);
  fs.renameSync(file + '.part', file);
  return file;
}

// ---- Zustand für die Rollback-Erkennung ----
const stateFile = (dir) => path.join(dir, 'update-state.json');
function markInstalling(dir, from, to) {
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(stateFile(dir), JSON.stringify({ status: 'installing', from, to }));
}
// Beim nächsten Start: lief das Update durch? 'none' | 'success' | 'failed'
function reconcile(dir, currentVersion) {
  let s;
  try { s = JSON.parse(fs.readFileSync(stateFile(dir), 'utf8')); } catch { return { result: 'none' }; }
  fs.rmSync(stateFile(dir), { force: true });
  if (s.status !== 'installing') return { result: 'none' };
  return s.to === currentVersion ? { result: 'success', version: s.to } : { result: 'failed', from: s.from, to: s.to, running: currentVersion };
}

module.exports = { checkForUpdate, downloadUpdate, verifyManifest, isNewer, markInstalling, reconcile, UpdateError, ALLOWED_HOSTS };
