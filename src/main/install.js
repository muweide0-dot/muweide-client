// Installation von Minecraft-Versionen anhand der offiziellen Mojang-Metadaten.
const fs = require('fs');
const os = require('os');
const path = require('path');
const { download, getJson, pool, DownloadError } = require('./download');
const { readZip } = require('./zip');

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const ASSET_URL = 'https://resources.download.minecraft.net';

function currentOs() {
  return {
    name: { win32: 'windows', darwin: 'osx', linux: 'linux' }[process.platform] || process.platform,
    arch: process.arch === 'ia32' ? 'x86' : process.arch,
    version: os.release(),
  };
}

function ruleAllowed(rules, features = {}, osInfo = currentOs()) {
  if (!rules || !rules.length) return true;
  let allowed = false;
  for (const r of rules) {
    let match = true;
    if (r.os) {
      if (r.os.name && r.os.name !== osInfo.name) match = false;
      if (r.os.arch && r.os.arch !== osInfo.arch) match = false;
      if (r.os.version && !new RegExp(r.os.version).test(osInfo.version || '')) match = false;
    }
    for (const [k, v] of Object.entries(r.features || {})) if (!!features[k] !== v) match = false;
    if (match) allowed = r.action === 'allow';
  }
  return allowed;
}

// Vererbung (Fabric/Forge-Profile setzen "inheritsFrom" auf die Vanilla-Version)
function mergeVersion(parent, child) {
  const merged = { ...parent, ...child };
  merged.libraries = [...(child.libraries || []), ...(parent.libraries || [])]; // Kind zuerst: gewinnt beim Entdoppeln
  if (parent.arguments || child.arguments) {
    merged.arguments = {
      game: [...(parent.arguments?.game || []), ...(child.arguments?.game || [])],
      jvm: [...(parent.arguments?.jvm || []), ...(child.arguments?.jvm || [])],
    };
  }
  merged.jarId = parent.jarId || parent.id;
  delete merged.inheritsFrom;
  return merged;
}

const versionFile = (gameDir, id) => path.join(gameDir, 'versions', id, `${id}.json`);

function loadVersion(gameDir, id) {
  let v;
  try { v = JSON.parse(fs.readFileSync(versionFile(gameDir, id), 'utf8')); }
  catch { throw new DownloadError(`Version ${id} ist nicht installiert oder beschädigt.`); }
  return v.inheritsFrom ? mergeVersion(loadVersion(gameDir, v.inheritsFrom), v) : { ...v, jarId: v.id };
}

function mavenPath(name, classifier) {
  const [g, a, v, c] = name.split(':');
  const cl = classifier || c;
  return `${g.replace(/\./g, '/')}/${a}/${v}/${a}-${v}${cl ? '-' + cl : ''}.jar`;
}

// Liefert die Bibliotheken, die für dieses Betriebssystem gebraucht werden (entdoppelt).
function resolveLibraries(version, features = {}, osInfo = currentOs()) {
  const out = [], seen = new Set();
  for (const lib of version.libraries || []) {
    if (!ruleAllowed(lib.rules, features, osInfo)) continue;
    const [group, artifact, , nameClassifier] = lib.name.split(':');
    const nativeName = lib.natives?.[osInfo.name];
    let classifier = nameClassifier, art;
    if (nativeName) {
      classifier = nativeName.replace('${arch}', osInfo.arch === 'x64' ? '64' : '32');
      art = lib.downloads?.classifiers?.[classifier];
    } else art = lib.downloads?.artifact;
    if (!art) {
      const p = mavenPath(lib.name, classifier);
      art = { path: p, url: (lib.url || 'https://libraries.minecraft.net/').replace(/\/?$/, '/') + p };
    }
    const key = `${group}:${artifact}:${classifier || ''}`;
    if (seen.has(key)) continue;
    seen.add(key);
    out.push({ key, name: lib.name, path: art.path, url: art.url, sha1: art.sha1, native: !!nativeName, exclude: lib.extract?.exclude || [] });
  }
  return out;
}

const libFile = (gameDir, lib) => path.join(gameDir, 'libraries', lib.path);

function extractNatives(gameDir, version, libs) {
  const dir = path.join(gameDir, 'versions', version.id, 'natives');
  fs.mkdirSync(dir, { recursive: true });
  for (const lib of libs.filter((l) => l.native)) {
    const zip = readZip(fs.readFileSync(libFile(gameDir, lib)));
    for (const e of zip.entries) {
      if (e.name.endsWith('/') || e.name.startsWith('META-INF/') || lib.exclude.some((x) => e.name.startsWith(x))) continue;
      const target = path.join(dir, path.basename(e.name));
      fs.writeFileSync(target, zip.read(e));
    }
  }
  return dir;
}

async function fetchManifestEntry(id, fetch) {
  const manifest = await getJson(MANIFEST_URL, fetch);
  const entry = manifest.versions.find((v) => v.id === id);
  if (!entry) throw new DownloadError(`Minecraft ${id} wurde von Mojang nicht gefunden.`);
  return entry;
}

// Lädt Versions-JSON (falls lokal nicht vorhanden), Client-JAR, Bibliotheken und Assets.
async function installVersion(gameDir, id, { fetch = globalThis.fetch, onProgress = () => {} } = {}) {
  const file = versionFile(gameDir, id);
  if (!fs.existsSync(file)) {
    onProgress({ stage: `Version ${id} laden`, done: 0, total: 1 });
    const entry = await fetchManifestEntry(id, fetch);
    await download(entry.url, file, { sha1: entry.sha1, fetch });
  }
  const raw = JSON.parse(fs.readFileSync(file, 'utf8'));
  if (raw.inheritsFrom) await installVersion(gameDir, raw.inheritsFrom, { fetch, onProgress });

  const version = loadVersion(gameDir, id);
  const jar = path.join(gameDir, 'versions', version.jarId, `${version.jarId}.jar`);
  const client = version.downloads?.client;
  if (!client) throw new DownloadError(`Version ${id} hat keine Client-Datei.`);
  await download(client.url, jar, { sha1: client.sha1, fetch });

  const libs = resolveLibraries(version);
  let done = 0;
  await pool(libs, 8, async (lib) => {
    await download(lib.url, libFile(gameDir, lib), { sha1: lib.sha1, fetch });
    onProgress({ stage: 'Bibliotheken', done: ++done, total: libs.length });
  });

  if (version.assetIndex) {
    const idx = version.assetIndex;
    const idxFile = path.join(gameDir, 'assets', 'indexes', `${idx.id}.json`);
    await download(idx.url, idxFile, { sha1: idx.sha1, fetch });
    const objects = Object.values(JSON.parse(fs.readFileSync(idxFile, 'utf8')).objects);
    let n = 0;
    await pool(objects, 16, async (o) => {
      const p = `${o.hash.slice(0, 2)}/${o.hash}`;
      await download(`${ASSET_URL}/${p}`, path.join(gameDir, 'assets', 'objects', p), { sha1: o.hash, fetch });
      if (++n % 25 === 0 || n === objects.length) onProgress({ stage: 'Assets', done: n, total: objects.length });
    });
  }
  return { version, libs };
}

module.exports = { currentOs, ruleAllowed, mergeVersion, loadVersion, mavenPath, resolveLibraries, libFile, extractNatives, installVersion, versionFile, MANIFEST_URL };
