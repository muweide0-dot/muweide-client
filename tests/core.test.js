const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { createStore, DEFAULTS } = require('../src/main/settings');
const { pickVersions, isSupported } = require('../src/main/versions');

const tmpFile = () => path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-')), 'settings.json');

test('Standardwerte beim ersten Start', () => {
  assert.deepStrictEqual(createStore(tmpFile()).get(), DEFAULTS);
});

test('Einstellungen werden gespeichert und wieder geladen', () => {
  const file = tmpFile();
  assert.ok(createStore(file).update({ ramMb: 8192, language: 'en' }).ok);
  const again = createStore(file).get();
  assert.strictEqual(again.ramMb, 8192);
  assert.strictEqual(again.language, 'en');
});

test('Ungültige Werte werden abgelehnt und nicht gespeichert', () => {
  const store = createStore(tmpFile());
  assert.ok(!store.update({ ramMb: 10 }).ok);
  assert.ok(!store.update({ language: 'fr' }).ok);
  assert.ok(!store.update({ foo: 1 }).ok);
  assert.strictEqual(store.get().ramMb, DEFAULTS.ramMb);
});

test('Beschädigte Datei fällt auf Standardwerte zurück', () => {
  const file = tmpFile();
  fs.writeFileSync(file, '{kaputt');
  assert.deepStrictEqual(createStore(file).get(), DEFAULTS);
});

test('Ungültige gespeicherte Werte werden ignoriert', () => {
  const file = tmpFile();
  fs.writeFileSync(file, JSON.stringify({ ramMb: 5, language: 'en' }));
  const s = createStore(file).get();
  assert.strictEqual(s.ramMb, DEFAULTS.ramMb);
  assert.strictEqual(s.language, 'en');
});

test('Unterstützte Versionen', () => {
  for (const v of ['1.8.9', '1.12.2', '1.16.5', '1.20.1', '1.21', '1.21.4']) assert.ok(isSupported(v), v);
  for (const v of ['1.7.10', '1.20.2', '1.210', '24w01a']) assert.ok(!isSupported(v), v);
});

test('Manifest: nur unterstützte Releases, neueste zuerst', () => {
  const out = pickVersions({ versions: [
    { id: '1.8.9', type: 'release', releaseTime: '2015-12-09T00:00:00+00:00', url: 'a' },
    { id: '1.21.4', type: 'release', releaseTime: '2024-12-03T00:00:00+00:00', url: 'b' },
    { id: '1.21.5-pre1', type: 'snapshot', releaseTime: '2025-02-01T00:00:00+00:00', url: 'c' },
    { id: '1.7.10', type: 'release', releaseTime: '2014-06-26T00:00:00+00:00', url: 'd' },
  ] });
  assert.deepStrictEqual(out.map((v) => v.id), ['1.21.4', '1.8.9']);
});
