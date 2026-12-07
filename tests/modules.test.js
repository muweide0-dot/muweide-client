const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { MODULES, CATEGORIES, defaults, validate, createModuleStore } = require('../src/main/modules');

const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-'));

test('Jedes Modul hat Kategorie, eindeutige ID und gültige Standardwerte', () => {
  assert.strictEqual(new Set(MODULES.map((m) => m.id)).size, MODULES.length);
  for (const m of MODULES) assert.ok(CATEGORIES.includes(m.category), m.id);
  assert.ok(validate(Object.fromEntries(Object.entries(defaults()).map(([id, v]) => [id, v]))).ok);
  for (const c of CATEGORIES) assert.ok(MODULES.some((m) => m.category === c), c);
});

test('Prüfung: unbekannte Module/Einstellungen und falsche Werte', () => {
  assert.ok(!validate({ nix: { enabled: true } }).ok);
  assert.ok(!validate({ cps: { foo: 1 } }).ok);
  assert.ok(!validate({ cps: { enabled: 'ja' } }).ok);
  assert.ok(!validate({ cps: { color: 'rot' } }).ok);
  assert.ok(!validate({ cps: { x: -1 } }).ok);
  assert.ok(!validate({ hitsound: { sound: 'boom' } }).ok);
  assert.ok(validate({ cps: { enabled: true, color: '#8B35FF', x: 10 }, hitsound: { sound: 'bell' } }).ok);
});

test('Speichern, Neu laden, Zurücksetzen, Export für die Spiel-Mod', () => {
  const dir = tmp(), file = path.join(dir, 'modules.json');
  const s = createModuleStore(file);
  assert.strictEqual(s.get().cps.enabled, false);
  assert.ok(s.update({ cps: { enabled: true, x: 50 }, crosshair: { enabled: true, size: 9 } }).ok);
  assert.ok(!s.update({ cps: { x: 99999 } }).ok);
  assert.strictEqual(s.get().cps.x, 50);
  const again = createModuleStore(file).get();
  assert.deepStrictEqual([again.cps.enabled, again.cps.x, again.crosshair.size, again.fps.enabled], [true, 50, 9, false]);
  s.reset('cps');
  assert.deepStrictEqual([s.get().cps.enabled, s.get().cps.x], [false, 4]);
  assert.ok(!s.reset('nix').ok);

  const inst = path.join(dir, 'inst');
  s.exportTo(inst);
  assert.strictEqual(JSON.parse(fs.readFileSync(path.join(inst, 'config', 'muweide.json'), 'utf8')).crosshair.size, 9);
});

test('Beschädigte oder manipulierte Datei fällt auf Standardwerte zurück', () => {
  const file = path.join(tmp(), 'm.json');
  fs.writeFileSync(file, JSON.stringify({ cps: { enabled: true, x: 'bösartig' }, nix: { enabled: true } }));
  const g = createModuleStore(file).get();
  assert.deepStrictEqual([g.cps.enabled, g.cps.x, 'nix' in g], [true, 4, false]);
  fs.writeFileSync(file, '{kaputt');
  assert.deepStrictEqual(createModuleStore(file).get(), defaults());
});
