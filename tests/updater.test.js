const test = require('node:test');
const assert = require('node:assert');
const crypto = require('crypto');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { checkForUpdate, downloadUpdate, verifyManifest, isNewer, markInstalling, reconcile } = require('../src/main/updater');

const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-'));
const keys = crypto.generateKeyPairSync('ed25519');
const pub = keys.publicKey.export({ type: 'spki', format: 'pem' });
const installer = Buffer.from('FAKE-INSTALLER-BYTES');
const mk = (over = {}) => Buffer.from(JSON.stringify({ version: '0.2.0', url: 'https://github.com/o/r/releases/download/v0.2.0/setup.exe', sha256: crypto.createHash('sha256').update(installer).digest('hex'), size: installer.length, ...over }));
const sign = (b, k = keys.privateKey) => crypto.sign(null, b, k);
const serve = (files) => async (url) => files[url] ? { ok: true, status: 200, arrayBuffer: async () => files[url] } : { ok: false, status: 404 };
const URL0 = 'https://github.com/o/r/releases/latest/download/update.json';

test('Versionsvergleich', () => {
  assert.ok(isNewer('0.2.0', '0.1.9') && isNewer('1.0.0', '0.99.99') && isNewer('0.1.10', '0.1.9'));
  assert.ok(!isNewer('0.1.0', '0.1.0') && !isNewer('0.0.9', '0.1.0') && !isNewer('abc', '0.1.0'));
});

test('Neues Update mit gültiger Signatur wird erkannt', async () => {
  const m = mk();
  const f = serve({ [URL0]: m, [URL0 + '.sig']: sign(m) });
  const r = await checkForUpdate({ fetch: f, manifestUrl: URL0, publicKey: pub, currentVersion: '0.1.0' });
  assert.strictEqual(r.available, true);
  assert.strictEqual(r.manifest.version, '0.2.0');
  assert.deepStrictEqual(await checkForUpdate({ fetch: f, manifestUrl: URL0, publicKey: pub, currentVersion: '0.2.0' }), { available: false });
});

test('Kein Release (404) heißt: kein Update, kein Fehler', async () => {
  assert.deepStrictEqual(await checkForUpdate({ fetch: serve({}), manifestUrl: URL0, publicKey: pub, currentVersion: '0.1.0' }), { available: false });
});

test('Gefälschte oder veränderte Manifeste werden abgelehnt', async () => {
  const m = mk(), other = crypto.generateKeyPairSync('ed25519');
  await assert.rejects(checkForUpdate({ fetch: serve({ [URL0]: m, [URL0 + '.sig']: sign(m, other.privateKey) }), manifestUrl: URL0, publicKey: pub, currentVersion: '0.1.0' }), /Signatur/);
  const tampered = mk({ sha256: 'a'.repeat(64) });
  await assert.rejects(checkForUpdate({ fetch: serve({ [URL0]: tampered, [URL0 + '.sig']: sign(m) }), manifestUrl: URL0, publicKey: pub, currentVersion: '0.1.0' }), /Signatur/);
  assert.throws(() => verifyManifest(m, sign(m), ''), /nicht eingerichtet/);
});

test('Signierte, aber unsichere Manifeste werden abgelehnt', () => {
  const bad = (over, re) => { const m = mk(over); assert.throws(() => verifyManifest(m, sign(m), pub), re); };
  bad({ url: 'https://evil.example.com/setup.exe' }, /nicht vertrauenswürdig/);
  bad({ url: 'http://github.com/setup.exe' }, /nicht vertrauenswürdig/);
  bad({ sha256: 'xyz' }, /unvollständig/);
  bad({ version: 'neu' }, /unvollständig/);
  bad({ size: 0 }, /unvollständig/);
});

test('Download: Prüfsumme und Größe werden geprüft, nichts bleibt bei Fehler liegen', async () => {
  const m = verifyManifest(mk(), sign(mk()), pub), dir = tmp();
  const file = await downloadUpdate({ fetch: serve({ [m.url]: installer }), manifest: m, dir });
  assert.deepStrictEqual(fs.readFileSync(file), installer);
  const dir2 = tmp();
  await assert.rejects(downloadUpdate({ fetch: serve({ [m.url]: Buffer.from('X'.repeat(installer.length)) }), manifest: m, dir: dir2 }), /Prüfsumme/);
  await assert.rejects(downloadUpdate({ fetch: serve({ [m.url]: Buffer.from('kurz') }), manifest: m, dir: dir2 }), /Größe/);
  await assert.rejects(downloadUpdate({ fetch: serve({}), manifest: m, dir: dir2 }), /nicht gefunden/);
  assert.ok(!fs.existsSync(dir2) || fs.readdirSync(dir2).length === 0);
});

test('Rollback-Erkennung: Erfolg, Fehlschlag, kein Update', () => {
  const dir = tmp();
  assert.deepStrictEqual(reconcile(dir, '0.1.0'), { result: 'none' });
  markInstalling(dir, '0.1.0', '0.2.0');
  assert.deepStrictEqual(reconcile(dir, '0.2.0'), { result: 'success', version: '0.2.0' });
  assert.deepStrictEqual(reconcile(dir, '0.2.0'), { result: 'none' }); // Zustand wurde aufgeräumt
  markInstalling(dir, '0.1.0', '0.2.0');
  assert.deepStrictEqual(reconcile(dir, '0.1.0'), { result: 'failed', from: '0.1.0', to: '0.2.0', running: '0.1.0' });
});

test('Werkzeuge keygen und sign-update erzeugen ein Manifest, das die App akzeptiert', () => {
  const dir = tmp(), root = path.join(__dirname, '..');
  execFileSync('node', [path.join(root, 'tools/keygen.js')], { cwd: dir });
  fs.writeFileSync(path.join(dir, 'setup.exe'), installer);
  const url = 'https://github.com/o/r/releases/download/v0.3.0/setup.exe';
  execFileSync('node', [path.join(root, 'tools/sign-update.js'), 'setup.exe', '0.3.0', url], { cwd: dir });
  const m = verifyManifest(fs.readFileSync(path.join(dir, 'update.json')), fs.readFileSync(path.join(dir, 'update.json.sig')), fs.readFileSync(path.join(dir, 'update-public.pem'), 'utf8'));
  assert.deepStrictEqual([m.version, m.size], ['0.3.0', installer.length]);
});
