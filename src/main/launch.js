// Baut die Java-Startzeile für Minecraft und startet das Spiel.
const fs = require('fs');
const path = require('path');
const { spawn, spawnSync } = require('child_process');
const { currentOs, ruleAllowed, resolveLibraries, libFile, extractNatives } = require('./install');

const LAUNCHER_VERSION = '0.1.0';

function expand(list, features, osInfo, vars) {
  const sub = (s) => s.replace(/\$\{(\w+)\}/g, (m, k) => (k in vars ? vars[k] : m));
  const out = [];
  for (const a of list) {
    if (typeof a === 'string') out.push(sub(a));
    else if (ruleAllowed(a.rules, features, osInfo)) out.push(...[].concat(a.value).map(sub));
  }
  return out;
}

// opts: { version, gameDir, instanceDir, session:{token,uuid,name}, javaPath, ramMb, jvmArgs, width, height, osInfo }
function buildLaunch(opts) {
  const { version, gameDir, instanceDir, session, osInfo = currentOs() } = opts;
  const features = { has_custom_resolution: true, is_demo_user: false };
  const libs = resolveLibraries(version, features, osInfo);
  const jar = path.join(gameDir, 'versions', version.jarId, `${version.jarId}.jar`);
  const sep = osInfo.name === 'windows' ? ';' : ':';
  const classpath = [...libs.filter((l) => !l.native).map((l) => libFile(gameDir, l)), jar].join(sep);

  const vars = {
    auth_player_name: session.name, auth_uuid: session.uuid, auth_access_token: session.token, auth_session: session.token,
    auth_xuid: '', clientid: '', user_type: 'msa', user_properties: '{}',
    version_name: version.id, version_type: version.type || 'release', game_directory: instanceDir,
    assets_root: path.join(gameDir, 'assets'), game_assets: path.join(gameDir, 'assets'),
    assets_index_name: version.assetIndex?.id || version.assets || '',
    natives_directory: path.join(gameDir, 'versions', version.id, 'natives'),
    library_directory: path.join(gameDir, 'libraries'), classpath_separator: sep,
    launcher_name: 'MUWEIDE', launcher_version: LAUNCHER_VERSION, classpath,
    resolution_width: String(opts.width), resolution_height: String(opts.height),
  };

  let jvm, game;
  if (version.arguments) {
    jvm = expand(version.arguments.jvm || [], features, osInfo, vars);
    game = expand(version.arguments.game || [], features, osInfo, vars);
  } else { // ältere Versionen (bis 1.12.2)
    jvm = expand(['-Djava.library.path=${natives_directory}', '-cp', '${classpath}'], features, osInfo, vars);
    game = expand((version.minecraftArguments || '').split(/\s+/).filter(Boolean), features, osInfo, vars);
    game.push('--width', vars.resolution_width, '--height', vars.resolution_height);
  }
  const user = (opts.jvmArgs || '').split(/\s+/).filter(Boolean);
  return {
    libs, natives: libs.some((l) => l.native),
    args: [`-Xmx${opts.ramMb}M`, ...user, ...jvm, version.mainClass, ...game],
    cwd: instanceDir,
  };
}

function parseJavaMajor(text) {
  const m = /version "(\d+)(?:\.(\d+))?/.exec(text);
  if (!m) return null;
  return m[1] === '1' ? Number(m[2]) : Number(m[1]);
}

function checkJava(javaPath, required) {
  const bin = javaPath || 'java';
  const r = spawnSync(bin, ['-version'], { encoding: 'utf8' });
  if (r.error) return { ok: false, error: 'Java wurde nicht gefunden. Bitte Java installieren (z. B. Adoptium Temurin) oder den Pfad in den Einstellungen setzen.' };
  const major = parseJavaMajor(r.stderr + r.stdout);
  if (!major) return { ok: false, error: 'Die Java-Version konnte nicht erkannt werden.' };
  if (major < required) return { ok: false, error: `Diese Minecraft-Version braucht Java ${required} oder neuer, gefunden wurde Java ${major}.` };
  return { ok: true, bin, major };
}

// options.txt: einzelne Schlüssel setzen, ohne den Rest zu verändern
function applyOptions(instanceDir, values) {
  const file = path.join(instanceDir, 'options.txt');
  let lines = [];
  try { lines = fs.readFileSync(file, 'utf8').split(/\r?\n/).filter(Boolean); } catch { /* neue Instanz */ }
  for (const [k, v] of Object.entries(values)) {
    const i = lines.findIndex((l) => l.startsWith(k + ':'));
    if (i >= 0) lines[i] = `${k}:${v}`; else lines.push(`${k}:${v}`);
  }
  fs.mkdirSync(instanceDir, { recursive: true });
  fs.writeFileSync(file, lines.join('\n') + '\n');
}

// Sucht nach einem Absturzbericht, der nach `since` entstanden ist
function findCrash(instanceDir, since) {
  for (const [dir, re] of [[path.join(instanceDir, 'crash-reports'), /\.txt$/], [instanceDir, /^hs_err_pid.*\.log$/]]) {
    try {
      const f = fs.readdirSync(dir).filter((n) => re.test(n)).map((n) => path.join(dir, n))
        .filter((p) => fs.statSync(p).mtimeMs >= since).sort().pop();
      if (f) return f;
    } catch { /* kein Ordner */ }
  }
  return null;
}

// Startet Java und meldet Logzeilen sowie das Ende. Das Token wird aus allen Logzeilen entfernt.
function run({ java, args, cwd, token, onLog, onExit }) {
  const since = Date.now();
  const proc = spawn(java, args, { cwd, windowsHide: false });
  const clean = (s) => (token ? s.split(token).join('***') : s);
  const feed = (buf) => buf.toString().split(/\r?\n/).filter(Boolean).forEach((l) => onLog(clean(l)));
  proc.stdout.on('data', feed);
  proc.stderr.on('data', feed);
  proc.on('error', (e) => onExit({ code: -1, error: `Java konnte nicht gestartet werden: ${e.code || e.message}` }));
  proc.on('exit', (code) => onExit({ code, crash: code === 0 ? null : findCrash(cwd, since) }));
  return proc;
}

module.exports = { buildLaunch, parseJavaMajor, checkJava, applyOptions, findCrash, run, extractNatives };
