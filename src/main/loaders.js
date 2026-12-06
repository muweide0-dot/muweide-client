// Fabric, Forge und NeoForge: Metadaten holen, installieren, lokal wiederfinden.
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { download, getJson, DownloadError } = require('./download');
const { versionFile } = require('./install');

const FABRIC = 'https://meta.fabricmc.net/v2/versions/loader';
const FORGE_PROMOS = 'https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json';
const NEO_VERSIONS = 'https://maven.neoforged.net/api/maven/versions/releases/net/neoforged/neoforge';

// Forge: Maven-Version ist "<mc>-<forge>", bei 1.8.9 zusätzlich mit angehängtem "-<mc>"
function forgeFullVersion(promos, mc) {
  const v = promos.promos?.[`${mc}-recommended`] || promos.promos?.[`${mc}-latest`];
  if (!v) return null;
  return mc === '1.8.9' ? `${mc}-${v}-${mc}` : `${mc}-${v}`;
}
const forgeInstallerUrl = (full) => `https://maven.minecraftforge.net/net/minecraftforge/forge/${full}/forge-${full}-installer.jar`;

// NeoForge: Minecraft 1.21.x -> Versionen "21.x.y" (1.21 -> 21.0.y). Neueste stabile.
function pickNeoForge(versions, mc) {
  const m = /^1\.(\d+)(?:\.(\d+))?$/.exec(mc);
  if (!m || Number(m[1]) < 20) return null;
  const prefix = `${m[1]}.${m[2] || 0}.`;
  const num = (v) => v.split(/[.-]/).map((x) => parseInt(x, 10) || 0);
  const cmp = (a, b) => { const x = num(a), y = num(b); for (let i = 0; i < 3; i++) if (x[i] !== y[i]) return x[i] - y[i]; return 0; };
  return versions.filter((v) => v.startsWith(prefix) && !/alpha|beta|snapshot/i.test(v)).sort(cmp).pop() || null;
}
const neoInstallerUrl = (v) => `https://maven.neoforged.net/releases/net/neoforged/neoforge/${v}/neoforge-${v}-installer.jar`;

// Sucht ein bereits installiertes Loader-Profil für diese Minecraft-Version
function findInstalledLoader(gameDir, mc, loader) {
  let dirs = [];
  try { dirs = fs.readdirSync(path.join(gameDir, 'versions')); } catch { return null; }
  const match = (id) => (loader === 'fabric' ? id.startsWith('fabric-loader-')
    : loader === 'neoforge' ? id.startsWith('neoforge') : /forge/i.test(id) && !id.startsWith('neoforge'));
  return dirs.filter((id) => {
    if (!match(id)) return false;
    try { return JSON.parse(fs.readFileSync(versionFile(gameDir, id), 'utf8')).inheritsFrom === mc; } catch { return false; }
  }).sort().pop() || null;
}

async function installFabric(gameDir, mc, fetch) {
  const list = await getJson(`${FABRIC}/${mc}`, fetch);
  const best = list.find((x) => x.loader?.stable) || list[0];
  if (!best) throw new DownloadError(`Fabric unterstützt Minecraft ${mc} nicht.`);
  const profile = await getJson(`${FABRIC}/${mc}/${best.loader.version}/profile/json`, fetch);
  const file = versionFile(gameDir, profile.id);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(profile));
  return profile.id;
}

function runInstaller(java, jar, gameDir, onLog) {
  fs.mkdirSync(gameDir, { recursive: true });
  const profiles = path.join(gameDir, 'launcher_profiles.json'); // verlangt der Forge/NeoForge-Installer
  if (!fs.existsSync(profiles)) fs.writeFileSync(profiles, JSON.stringify({ profiles: {} }));
  return new Promise((resolve, reject) => {
    const p = spawn(java, ['-jar', jar, '--installClient', gameDir]);
    const feed = (b) => b.toString().split(/\r?\n/).filter(Boolean).forEach(onLog);
    p.stdout.on('data', feed); p.stderr.on('data', feed);
    p.on('error', () => reject(new DownloadError('Der Installer konnte nicht gestartet werden.')));
    p.on('exit', (code) => (code === 0 ? resolve() : reject(new DownloadError(`Der Installer ist mit Fehler ${code} beendet.`))));
  });
}

async function installForgeLike(gameDir, mc, loader, { java, fetch, onLog }) {
  let url, name;
  if (loader === 'forge') {
    const full = forgeFullVersion(await getJson(FORGE_PROMOS, fetch), mc);
    if (!full) throw new DownloadError(`Für Minecraft ${mc} gibt es kein Forge.`);
    url = forgeInstallerUrl(full); name = `forge-${full}-installer.jar`;
  } else {
    const v = pickNeoForge((await getJson(NEO_VERSIONS, fetch)).versions || [], mc);
    if (!v) throw new DownloadError(`Für Minecraft ${mc} gibt es kein NeoForge (nur 1.20.2 und neuer).`);
    url = neoInstallerUrl(v); name = `neoforge-${v}-installer.jar`;
  }
  const jar = path.join(gameDir, 'installers', name);
  await download(url, jar, { fetch });
  await runInstaller(java, jar, gameDir, onLog);
  const id = findInstalledLoader(gameDir, mc, loader);
  if (!id) throw new DownloadError('Nach der Installation wurde das Profil nicht gefunden.');
  return id;
}

// Gibt die Versions-ID zurück, mit der gestartet wird.
async function ensureLoader(gameDir, mc, loader, ctx) {
  if (loader === 'vanilla') return mc;
  const existing = findInstalledLoader(gameDir, mc, loader);
  if (existing) return existing;
  if (loader === 'fabric') return installFabric(gameDir, mc, ctx.fetch);
  return installForgeLike(gameDir, mc, loader, ctx);
}

module.exports = { forgeFullVersion, forgeInstallerUrl, pickNeoForge, findInstalledLoader, ensureLoader };
