// Mod-Quellen: Modrinth (ohne Schlüssel) und CurseForge (mit eigenem API-Schlüssel)
const path = require('path');
const { download, getJson, DownloadError } = require('./download');
const { safeName } = require('./mods');

const UA = { 'User-Agent': 'muweide0-dot/muweide-client/0.1.0' };
const withUA = (fetch) => (url, opts = {}) => fetch(url, { ...opts, headers: { ...UA, ...opts.headers } });
const MODRINTH = 'https://api.modrinth.com/v2';

const modrinth = {
  async search(query, { mc, loader, fetch = globalThis.fetch }) {
    const facets = JSON.stringify([['project_type:mod'], [`versions:${mc}`], [`categories:${loader}`]]);
    const data = await getJson(`${MODRINTH}/search?${new URLSearchParams({ query, facets, limit: '20' })}`, withUA(fetch));
    return data.hits.map((h) => ({ id: h.project_id, title: h.title, description: h.description, downloads: h.downloads, author: h.author, icon: h.icon_url || '' }));
  },

  // Installiert das Projekt und alle benötigten Abhängigkeiten. Gibt die installierten Dateinamen zurück.
  async install(projectId, modsDir, { mc, loader, fetch = globalThis.fetch }, seen = new Set()) {
    if (seen.has(projectId)) return [];
    seen.add(projectId);
    const f = withUA(fetch);
    const q = new URLSearchParams({ game_versions: JSON.stringify([mc]), loaders: JSON.stringify([loader]) });
    const versions = await getJson(`${MODRINTH}/project/${projectId}/version?${q}`, f);
    const v = versions.find((x) => x.files?.length);
    if (!v) throw new DownloadError(`Keine Version für Minecraft ${mc} (${loader}) gefunden.`);
    const file = v.files.find((x) => x.primary) || v.files[0];
    if (!safeName(file.filename)) throw new DownloadError('Ungültiger Dateiname von Modrinth.');
    await download(file.url, path.join(modsDir, file.filename), { sha1: file.hashes?.sha1, fetch: f });
    const done = [file.filename];
    for (const dep of v.dependencies || []) {
      if (dep.dependency_type === 'required' && dep.project_id) done.push(...await modrinth.install(dep.project_id, modsDir, { mc, loader, fetch }, seen));
    }
    return done;
  },
};

const CF = 'https://api.curseforge.com/v1';
const CF_LOADER = { forge: 1, fabric: 4, neoforge: 6 };

const curseforge = {
  async search(query, { mc, loader, key, fetch = globalThis.fetch }) {
    if (!key) throw new DownloadError('Für CurseForge fehlt der API-Schlüssel (Einstellungen).');
    const q = new URLSearchParams({ gameId: '432', classId: '6', searchFilter: query, gameVersion: mc, modLoaderType: String(CF_LOADER[loader]), pageSize: '20' });
    const data = await getJson(`${CF}/mods/search?${q}`, (u, o) => fetch(u, { ...o, headers: { 'x-api-key': key, Accept: 'application/json' } }));
    return data.data.map((m) => ({ id: String(m.id), title: m.name, description: m.summary, downloads: m.downloadCount, author: m.authors?.[0]?.name || '', icon: m.logo?.thumbnailUrl || '' }));
  },
  async install(modId, modsDir, { mc, loader, key, fetch = globalThis.fetch }) {
    if (!key) throw new DownloadError('Für CurseForge fehlt der API-Schlüssel (Einstellungen).');
    const q = new URLSearchParams({ gameVersion: mc, modLoaderType: String(CF_LOADER[loader]) });
    const data = await getJson(`${CF}/mods/${encodeURIComponent(modId)}/files?${q}`, (u, o) => fetch(u, { ...o, headers: { 'x-api-key': key, Accept: 'application/json' } }));
    const file = data.data?.[0];
    if (!file) throw new DownloadError(`Keine Datei für Minecraft ${mc} (${loader}) gefunden.`);
    if (!file.downloadUrl) throw new DownloadError('Der Autor erlaubt keinen Download außerhalb von CurseForge.');
    if (!safeName(file.fileName)) throw new DownloadError('Ungültiger Dateiname von CurseForge.');
    const sha1 = file.hashes?.find((h) => h.algo === 1)?.value;
    await download(file.downloadUrl, path.join(modsDir, file.fileName), { sha1, fetch });
    return [file.fileName];
  },
};

module.exports = { modrinth, curseforge };
