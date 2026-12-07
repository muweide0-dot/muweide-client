// Ablauf "Spielen": installieren -> Loader -> Java prüfen -> starten
const fs = require('fs');
const path = require('path');
const { installVersion, loadVersion, resolveLibraries, extractNatives } = require('./install');
const { ensureLoader } = require('./loaders');
const { buildLaunch, checkJava, applyOptions, run } = require('./launch');

// Jede Version/Loader-Kombination bekommt einen eigenen Spielordner (eigene Mods, Resourcepacks, Welten)
const instanceDir = (gameDir, mc, loader) => path.join(gameDir, 'instances', `${mc}-${loader}`);

// settings: gespeicherte Einstellungen, session: { token, uuid, name }, gameDir: aufgelöstes Spielverzeichnis
async function play({ settings, session, gameDir, fetch, onProgress, onLog, onExit, modules, ingameJar }) {
  const mc = settings.selectedVersion;
  const java0 = checkJava(settings.javaPath, 8);
  if (!java0.ok) throw new Error(java0.error);

  await installVersion(gameDir, mc, { fetch, onProgress });
  onProgress({ stage: settings.loader === 'vanilla' ? 'Fertig installieren' : `${settings.loader} installieren`, done: 0, total: 1 });
  const id = await ensureLoader(gameDir, mc, settings.loader, { fetch, java: java0.bin, onLog });
  if (id !== mc) await installVersion(gameDir, id, { fetch, onProgress });

  const version = loadVersion(gameDir, id);
  const java = checkJava(settings.javaPath, version.javaVersion?.majorVersion || 8);
  if (!java.ok) throw new Error(java.error);

  const inst = instanceDir(gameDir, mc, settings.loader);
  const libs = resolveLibraries(version);
  if (libs.some((l) => l.native)) extractNatives(gameDir, version, libs);
  applyOptions(inst, { maxFps: settings.fpsLimit });
  if (modules) modules.exportTo(inst);
  // Spiel-Mod nur mit Fabric auf 1.21.x und nur, wenn sie mitgeliefert wurde
  if (ingameJar && settings.loader === 'fabric' && /^1\.21(\.|$)/.test(mc) && fs.existsSync(ingameJar)) {
    fs.mkdirSync(path.join(inst, 'mods'), { recursive: true });
    fs.copyFileSync(ingameJar, path.join(inst, 'mods', 'muweide-ingame.jar'));
  }

  const cmd = buildLaunch({ version, gameDir, instanceDir: inst, session, javaPath: java.bin,
    ramMb: settings.ramMb, jvmArgs: settings.jvmArgs, width: settings.width, height: settings.height });
  onProgress({ stage: 'Minecraft startet', done: 1, total: 1 });
  return run({ java: java.bin, args: cmd.args, cwd: cmd.cwd, token: session.token, onLog, onExit });
}

module.exports = { play, instanceDir };
