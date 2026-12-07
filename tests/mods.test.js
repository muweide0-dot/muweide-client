const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { listMods, toggleMod, removeMod, mcMatches } = require('../src/main/mods');
const { modrinth, curseforge } = require('../src/main/modsources');
const { listPacks, importPack, togglePack, removePack, ensureDefaultPack, DEFAULT_PACK } = require('../src/main/packs');
const { createZip, createPng, crc32 } = require('../src/main/zipwrite');
const { readZip } = require('../src/main/zip');
const { sha1 } = require('../src/main/download');

const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-'));
const jar = (dir, name, files) => fs.writeFileSync(path.join(dir, name), createZip(Object.fromEntries(Object.entries(files).map(([k, v]) => [k, Buffer.from(v)]))));
const fabric = (id, extra = {}) => ({ 'fabric.mod.json': JSON.stringify({ schemaVersion: 1, id, name: id.toUpperCase(), version: '1.0.0', ...extra }) });

test('Fabric-Versionsbedingungen', () => {
  assert.ok(mcMatches('>=1.20', '1.21.1'));
  assert.ok(mcMatches('>=1.20 <1.21', '1.20.4'));
  assert.ok(!mcMatches('>=1.20 <1.21', '1.21'));
  assert.ok(mcMatches('1.20.x', '1.20.1') && !mcMatches('1.20.x', '1.21'));
  assert.ok(mcMatches('~1.21', '1.21.4') && !mcMatches('~1.21', '1.20.1'));
  assert.ok(mcMatches('^1.16', '1.20.1'));
  assert.ok(mcMatches(['1.20.1', '1.21'], '1.21') && !mcMatches(['1.20.1', '1.21'], '1.19'));
  assert.ok(mcMatches('*', '1.8.9'));
});

test('Mods lesen: Fabric, Forge (toml), alt-Forge (mcmod.info), Probleme erkennen', () => {
  const d = tmp();
  jar(d, 'sodium.jar', fabric('sodium', { depends: { minecraft: '~1.21', fabricloader: '>=0.15' } }));
  jar(d, 'lithium.jar', fabric('lithium', { depends: { minecraft: '~1.20' } }));
  jar(d, 'needs.jar', fabric('needs', { depends: { 'fabric-api': '*', minecraft: '*' } }));
  jar(d, 'dup.jar', fabric('sodium'));
  jar(d, 'forgemod.jar', { 'META-INF/mods.toml': 'modLoader="javafml"\n[[mods]]\nmodId="coolmod"\nversion="2.1"\ndisplayName="Cool"' });
  jar(d, 'old.jar', { 'mcmod.info': JSON.stringify([{ modid: 'oldmod', name: 'Old', version: '0.5' }]) });
  jar(d, 'off.jar.disabled', fabric('ausgeschaltet'));
  fs.writeFileSync(path.join(d, 'kaputt.jar'), 'kein zip');
  jar(d, 'leer.jar', { 'x.txt': 'x' });
  fs.writeFileSync(path.join(d, 'notiz.txt'), 'ignorieren');

  const mods = Object.fromEntries(listMods(d, { loader: 'fabric', mc: '1.21.1' }).map((m) => [m.file, m]));
  assert.deepStrictEqual(Object.keys(mods).sort(), ['dup.jar', 'forgemod.jar', 'kaputt.jar', 'leer.jar', 'lithium.jar', 'needs.jar', 'off.jar.disabled', 'old.jar', 'sodium.jar']);
  assert.deepStrictEqual([mods['sodium.jar'].name, mods['sodium.jar'].version, mods['sodium.jar'].enabled], ['SODIUM', '1.0.0', true]);
  assert.ok(mods['sodium.jar'].problems.includes('duplicate:sodium'));
  assert.deepStrictEqual(mods['lithium.jar'].problems, ['mcversion']);
  assert.deepStrictEqual(mods['needs.jar'].problems, ['missing:fabric-api']);
  assert.deepStrictEqual(mods['forgemod.jar'].problems, ['wrongloader']);
  assert.strictEqual(mods['forgemod.jar'].version, '2.1');
  assert.strictEqual(mods['old.jar'].id, 'oldmod');
  assert.ok(!mods['off.jar.disabled'].enabled && mods['off.jar.disabled'].problems.length === 0);
  assert.deepStrictEqual(mods['kaputt.jar'].problems, ['unreadable']);
  assert.deepStrictEqual(mods['leer.jar'].problems, ['nometa']);
  assert.ok(!('depends' in mods['needs.jar']));
});

test('Mod aktivieren/deaktivieren/entfernen mit Pfad-Schutz', () => {
  const d = tmp();
  jar(d, 'a.jar', fabric('a'));
  toggleMod(d, 'a.jar');
  assert.ok(fs.existsSync(path.join(d, 'a.jar.disabled')));
  toggleMod(d, 'a.jar.disabled');
  assert.ok(fs.existsSync(path.join(d, 'a.jar')));
  assert.throws(() => toggleMod(d, '../a.jar'), /Ungültig/);
  assert.throws(() => removeMod(d, '..\\x.jar'), /Ungültig/);
  assert.throws(() => removeMod(d, 'a.txt'), /Ungültig/);
  removeMod(d, 'a.jar');
  assert.deepStrictEqual(fs.readdirSync(d), []);
});

test('Modrinth: Suche und Installation inkl. Pflicht-Abhängigkeit und Prüfsumme', async () => {
  const d = tmp();
  const main = Buffer.from('mainjar'), dep = Buffer.from('depjar');
  const routes = {
    '/search': () => ({ hits: [{ project_id: 'P1', title: 'Sodium', description: 'schnell', downloads: 5, author: 'jelly', icon_url: null }] }),
    '/project/P1/version': () => [{ files: [{ url: 'https://cdn/main.jar', filename: 'main.jar', primary: true, hashes: { sha1: sha1(main) } }], dependencies: [{ project_id: 'P2', dependency_type: 'required' }, { project_id: 'P3', dependency_type: 'optional' }] }],
    '/project/P2/version': () => [{ files: [{ url: 'https://cdn/dep.jar', filename: 'dep.jar', hashes: { sha1: sha1(dep) } }], dependencies: [{ project_id: 'P1', dependency_type: 'required' }] }],
  };
  const seenHeaders = [];
  const fetch = async (url, opts = {}) => {
    seenHeaders.push(opts.headers?.['User-Agent']);
    if (url === 'https://cdn/main.jar') return { ok: true, arrayBuffer: async () => main };
    if (url === 'https://cdn/dep.jar') return { ok: true, arrayBuffer: async () => dep };
    const hit = Object.keys(routes).find((r) => url.includes(r));
    return hit ? { ok: true, json: async () => routes[hit]() } : { ok: false, status: 404 };
  };
  const hits = await modrinth.search('sodium', { mc: '1.21.1', loader: 'fabric', fetch });
  assert.deepStrictEqual(hits[0], { id: 'P1', title: 'Sodium', description: 'schnell', downloads: 5, author: 'jelly', icon: '' });
  assert.deepStrictEqual(await modrinth.install('P1', d, { mc: '1.21.1', loader: 'fabric', fetch }), ['main.jar', 'dep.jar']); // Zyklus P2->P1 wird abgefangen
  assert.deepStrictEqual(fs.readdirSync(d).sort(), ['dep.jar', 'main.jar']);
  assert.ok(seenHeaders.every((h) => h && h.includes('muweide')));
  await assert.rejects(modrinth.install('P9', d, { mc: '1', loader: 'fabric', fetch }), /Server antwortet/);
});

test('Modrinth: gefährlicher Dateiname und falsche Prüfsumme werden abgelehnt', async () => {
  const d = tmp();
  const evil = async (url) => url.includes('/version') ? { ok: true, json: async () => [{ files: [{ url: 'u', filename: '../../evil.jar', hashes: {} }] }] } : { ok: false, status: 500 };
  await assert.rejects(modrinth.install('P', d, { mc: '1', loader: 'fabric', fetch: evil }), /Dateiname/);
  const bad = async (url) => url.includes('/version') ? { ok: true, json: async () => [{ files: [{ url: 'u', filename: 'a.jar', hashes: { sha1: 'x' } }] }] } : { ok: true, arrayBuffer: async () => Buffer.from('y') };
  await assert.rejects(modrinth.install('P', d, { mc: '1', loader: 'fabric', fetch: bad }), /Prüfsumme/);
  assert.deepStrictEqual(fs.readdirSync(d), []);
});

test('CurseForge: Schlüssel nötig, Suche, Download-Verbot erkannt', async () => {
  await assert.rejects(curseforge.search('x', { mc: '1.21', loader: 'fabric', key: '' }), /Schlüssel/);
  const fetch = async (url, o) => {
    assert.strictEqual(o.headers['x-api-key'], 'K');
    if (url.includes('/mods/search')) { assert.match(url, /modLoaderType=4/); return { ok: true, json: async () => ({ data: [{ id: 7, name: 'Mod', summary: 's', downloadCount: 1, authors: [{ name: 'a' }], logo: null }] }) }; }
    return { ok: true, json: async () => ({ data: [{ fileName: 'x.jar', downloadUrl: null }] }) };
  };
  assert.strictEqual((await curseforge.search('m', { mc: '1.21', loader: 'fabric', key: 'K', fetch }))[0].id, '7');
  await assert.rejects(curseforge.install('7', tmp(), { mc: '1.21', loader: 'fabric', key: 'K', fetch }), /außerhalb von CurseForge/);
});

test('ZIP/PNG-Schreiber: CRC stimmt, echtes unzip akzeptiert die Datei', () => {
  assert.strictEqual(crc32(Buffer.from('123456789')), 0xcbf43926);
  const d = tmp();
  fs.writeFileSync(path.join(d, 'z.zip'), createZip({ 'a/b.txt': Buffer.from('hallo'), 'c.txt': Buffer.from('welt') }));
  assert.match(execFileSync('unzip', ['-t', path.join(d, 'z.zip')], { encoding: 'utf8' }), /No errors detected/);
  assert.strictEqual(readZip(fs.readFileSync(path.join(d, 'z.zip'))).get('a/b.txt').toString(), 'hallo');
  fs.writeFileSync(path.join(d, 'p.png'), createPng(4, 4, [1, 2, 3, 255]));
  assert.match(execFileSync('python3', ['-c', `
import zlib,struct,sys
d=open(sys.argv[1],'rb').read(); assert d[:8]==b'\\x89PNG\\r\\n\\x1a\\n'
p=8;ok=0
while p<len(d):
    n=struct.unpack('>I',d[p:p+4])[0]; body=d[p+4:p+8+n]; crc=struct.unpack('>I',d[p+8+n:p+12+n])[0]
    assert zlib.crc32(body)==crc; ok+=1; p+=12+n
print('PNG ok',ok)`, path.join(d, 'p.png')], { encoding: 'utf8' }), /PNG ok 3/);
});

test('Texture Packs: Standard-Pack, Import, Aktivieren, Entfernen', () => {
  const root = tmp(), packs = path.join(root, 'resourcepacks'), inst = path.join(root, 'inst');
  ensureDefaultPack(packs, '1.21.1');
  let list = listPacks(packs, inst, '1.21.1');
  assert.strictEqual(list.length, 1);
  assert.deepStrictEqual([list[0].file, list[0].format, list[0].compatible, list[0].enabled, list[0].broken], [DEFAULT_PACK, 34, true, false, undefined]);
  assert.ok(list[0].icon.startsWith('data:image/png;base64,'));
  assert.match(list[0].description, /MUWEIDE PvP Default/);

  // eigenes Pack für falsche Version importieren
  const src = path.join(root, 'Mein Pack.zip');
  fs.writeFileSync(src, createZip({ 'pack.mcmeta': Buffer.from(JSON.stringify({ pack: { pack_format: 1, description: [{ text: '§aGrün' }, { text: ' Text' }] } })) }));
  assert.strictEqual(importPack(src, packs), 'Mein Pack.zip');
  assert.throws(() => importPack(src, packs), /schon vorhanden/);
  const bad = path.join(root, 'ohne.zip'); fs.writeFileSync(bad, createZip({ 'x.txt': Buffer.from('x') }));
  assert.throws(() => importPack(bad, packs), /pack.mcmeta/);
  assert.throws(() => importPack(path.join(root, 'a.txt'), packs), /ZIP/);

  fs.mkdirSync(inst, { recursive: true });
  fs.writeFileSync(path.join(inst, 'options.txt'), 'fov:70.0\nresourcePacks:["vanilla"]\n');
  togglePack(inst, DEFAULT_PACK, '1.21.1', true);
  togglePack(inst, 'Mein Pack.zip', '1.21.1', true);
  assert.strictEqual(fs.readFileSync(path.join(inst, 'options.txt'), 'utf8'), `fov:70.0\nresourcePacks:["vanilla","file/${DEFAULT_PACK}","file/Mein Pack.zip"]\n`);
  list = listPacks(packs, inst, '1.21.1');
  const mine = list.find((p) => p.file === 'Mein Pack.zip');
  assert.deepStrictEqual([mine.enabled, mine.compatible, mine.description], [true, false, 'Grün Text']);
  removePack(packs, inst, 'Mein Pack.zip', '1.21.1');
  assert.ok(!fs.existsSync(path.join(packs, 'Mein Pack.zip')));
  assert.ok(!fs.readFileSync(path.join(inst, 'options.txt'), 'utf8').includes('Mein Pack'));
  assert.throws(() => removePack(packs, inst, '../x', '1.21.1'), /Ungültig/);

  // ältere Version: kein "file/"-Präfix
  togglePack(inst, 'alt.zip', '1.8.9', true);
  assert.match(fs.readFileSync(path.join(inst, 'options.txt'), 'utf8'), /"alt.zip"\]/);
});
