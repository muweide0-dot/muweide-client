const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';

const SUPPORTED = ['1.8.9', '1.12.2', '1.16.5', '1.20.1'];
const isSupported = (id) => SUPPORTED.includes(id) || /^1\.21(\.\d+)?$/.test(id);

// Nimmt das offizielle Mojang-Manifest und liefert nur unterstützte Release-Versionen, neueste zuerst.
function pickVersions(manifest) {
  return (manifest.versions || [])
    .filter((v) => v.type === 'release' && isSupported(v.id))
    .map((v) => ({ id: v.id, releaseTime: v.releaseTime, url: v.url }))
    .sort((a, b) => b.releaseTime.localeCompare(a.releaseTime));
}

async function fetchVersions() {
  let res;
  try {
    res = await fetch(MANIFEST_URL, { signal: AbortSignal.timeout(10000) });
  } catch {
    return { ok: false, error: 'Keine Verbindung zu Mojang. Bitte Internetverbindung prüfen.' };
  }
  if (!res.ok) return { ok: false, error: `Mojang antwortet mit Fehler ${res.status}.` };
  try {
    return { ok: true, versions: pickVersions(await res.json()) };
  } catch {
    return { ok: false, error: 'Die Versionsliste von Mojang ist unlesbar.' };
  }
}

module.exports = { pickVersions, fetchVersions, isSupported };
