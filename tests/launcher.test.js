const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { sha1, download } = require('../src/main/download');
const { readZip } = require('../src/main/zip');
const { ruleAllowed, mergeVersion, resolveLibraries, mavenPath } = require('../src/main/install');
const { buildLaunch, parseJavaMajor, applyOptions } = require('../src/main/launch');
const { forgeFullVersion, pickNeoForge, findInstalledLoader } = require('../src/main/loaders');
const { play } = require('../src/main/launcher');

const tmp = () => fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-'));
const WIN = { name: 'windows', arch: 'x64', version: '10.0.19045' };
const LIN = { name: 'linux', arch: 'x64', version: '6.1' };

test('Regeln: OS, Architektur und Features', () => {
  assert.ok(ruleAllowed(undefined));
  assert.ok(ruleAllowed([{ action: 'allow' }, { action: 'disallow', os: { name: 'osx' } }], {}, WIN));
  assert.ok(!ruleAllowed([{ action: 'allow' }, { action: 'disallow', os: { name: 'windows' } }], {}, WIN));
  assert.ok(!ruleAllowed([{ action: 'allow', os: { name: 'windows', arch: 'x86' } }], {}, WIN));
  assert.ok(ruleAllowed([{ action: 'allow', os: { name: 'windows', version: '^10\\.' } }], {}, WIN));
  assert.ok(!ruleAllowed([{ action: 'allow', features: { is_demo_user: true } }], { is_demo_user: false }, WIN));
  assert.ok(ruleAllowed([{ action: 'allow', features: { has_custom_resolution: true } }], { has_custom_resolution: true }, WIN));
});

test('Bibliotheken: Natives pro OS, Maven-Pfad, Entdoppeln (Kind gewinnt)', () => {
  const v = { libraries: [
    { name: 'net.fabricmc:fabric-loader:0.16.0', url: 'https://maven.fabricmc.net/' },
    { name: 'org.ow2.asm:asm:9.7', url: 'https://maven.fabricmc.net/' },
    { name: 'org.ow2.asm:asm:9.2', downloads: { artifact: { path: 'x/asm-9.2.jar', url: 'u', sha1: 's' } } },
    { name: 'org.lwjgl:lwjgl-platform:2.9.4', natives: { windows: 'natives-windows-${arch}' },
      downloads: { classifiers: { 'natives-windows-64': { path: 'n.jar', url: 'nu', sha1: 'ns' } } },
      extract: { exclude: ['META-INF/'] } },
    { name: 'only:mac:1', rules: [{ action: 'allow', os: { name: 'osx' } }], downloads: { artifact: { path: 'm.jar', url: 'mu' } } },
  ] };
  const libs = resolveLibraries(v, {}, WIN);
  assert.deepStrictEqual(libs.map((l) => l.path), ['net/fabricmc/fabric-loader/0.16.0/fabric-loader-0.16.0.jar', 'org/ow2/asm/asm/9.7/asm-9.7.jar', 'n.jar']);
  assert.strictEqual(libs[0].url, 'https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.16.0/fabric-loader-0.16.0.jar');
  assert.ok(libs[2].native);
  assert.strictEqual(mavenPath('a.b:c:1:nat'), 'a/b/c/1/c-1-nat.jar');
});

test('Vererbung: Kind-Bibliotheken zuerst, Argumente zusammengeführt', () => {
  const parent = { id: '1.21', mainClass: 'P', libraries: [{ name: 'a:a:1' }], arguments: { game: ['--a'], jvm: ['-x'] }, assetIndex: { id: '17' } };
  const child = { id: 'fabric-loader-0.16-1.21', inheritsFrom: '1.21', mainClass: 'C', libraries: [{ name: 'b:b:1' }], arguments: { game: ['--b'], jvm: [] } };
  const m = mergeVersion({ ...parent, jarId: '1.21' }, child);
  assert.strictEqual(m.mainClass, 'C');
  assert.deepStrictEqual(m.libraries.map((l) => l.name), ['b:b:1', 'a:a:1']);
  assert.deepStrictEqual(m.arguments, { game: ['--a', '--b'], jvm: ['-x'] });
  assert.strictEqual(m.jarId, '1.21');
  assert.strictEqual(m.assetIndex.id, '17');
});

test('Startzeile (modern): Variablen, Regeln, Classpath, RAM', () => {
  const version = { id: '1.21', jarId: '1.21', type: 'release', mainClass: 'net.Main', assetIndex: { id: '17' }, libraries: [{ name: 'a:a:1', downloads: { artifact: { path: 'a.jar', url: 'u' } } }],
    arguments: {
      jvm: ['-Djava.library.path=${natives_directory}', '-cp', '${classpath}', { rules: [{ action: 'allow', os: { name: 'osx' } }], value: '-XstartOnFirstThread' }],
      game: ['--username', '${auth_player_name}', '--accessToken', '${auth_access_token}', '--uuid', '${auth_uuid}',
        { rules: [{ action: 'allow', features: { has_custom_resolution: true } }], value: ['--width', '${resolution_width}', '--height', '${resolution_height}'] },
        { rules: [{ action: 'allow', features: { is_demo_user: true } }], value: '--demo' }],
    } };
  const r = buildLaunch({ version, gameDir: '/g', instanceDir: '/g/i', session: { name: 'Steve', uuid: 'u-1', token: 'T' }, ramMb: 2048, jvmArgs: '-XX:+UseG1GC  -Dx=1', width: 1280, height: 720, osInfo: LIN });
  assert.deepStrictEqual(r.args.slice(0, 3), ['-Xmx2048M', '-XX:+UseG1GC', '-Dx=1']);
  assert.ok(!r.args.includes('-XstartOnFirstThread') && !r.args.includes('--demo'));
  assert.ok(r.args.includes(path.join('/g', 'libraries', 'a.jar') + ':' + path.join('/g', 'versions', '1.21', '1.21.jar')));
  assert.deepStrictEqual(r.args.slice(r.args.indexOf('net.Main')), ['net.Main', '--username', 'Steve', '--accessToken', 'T', '--uuid', 'u-1', '--width', '1280', '--height', '720']);
});

test('Java-Version erkennen', () => {
  assert.strictEqual(parseJavaMajor('openjdk version "1.8.0_392"'), 8);
  assert.strictEqual(parseJavaMajor('openjdk version "17.0.9" 2023-10-17'), 17);
  assert.strictEqual(parseJavaMajor('java version "21"'), 21);
  assert.strictEqual(parseJavaMajor('Müll'), null);
});

test('options.txt: nur der Schlüssel ändert sich', () => {
  const dir = tmp();
  fs.writeFileSync(path.join(dir, 'options.txt'), 'fov:70.0\nmaxFps:30\n');
  applyOptions(dir, { maxFps: 144, guiScale: 2 });
  assert.strictEqual(fs.readFileSync(path.join(dir, 'options.txt'), 'utf8'), 'fov:70.0\nmaxFps:144\nguiScale:2\n');
});

test('Forge/NeoForge: Versionswahl und lokale Erkennung', () => {
  const promos = { promos: { '1.20.1-recommended': '47.3.0', '1.20.1-latest': '47.4.0', '1.8.9-latest': '11.15.1.2318' } };
  assert.strictEqual(forgeFullVersion(promos, '1.20.1'), '1.20.1-47.3.0');
  assert.strictEqual(forgeFullVersion(promos, '1.8.9'), '1.8.9-11.15.1.2318-1.8.9');
  assert.strictEqual(forgeFullVersion(promos, '1.16.5'), null);
  const vs = ['20.4.1', '21.0.5', '21.1.9', '21.1.77', '21.1.100-beta', '21.4.10', '21.4.2'];
  assert.strictEqual(pickNeoForge(vs, '1.21.1'), '21.1.77');
  assert.strictEqual(pickNeoForge(vs, '1.21'), '21.0.5');
  assert.strictEqual(pickNeoForge(vs, '1.21.4'), '21.4.10');
  assert.strictEqual(pickNeoForge(vs, '1.16.5'), null);

  const gameDir = tmp();
  for (const [id, parent] of [['fabric-loader-0.16.0-1.21.1', '1.21.1'], ['neoforge-21.1.77', '1.21.1'], ['1.20.1-forge-47.3.0', '1.20.1']]) {
    fs.mkdirSync(path.join(gameDir, 'versions', id), { recursive: true });
    fs.writeFileSync(path.join(gameDir, 'versions', id, `${id}.json`), JSON.stringify({ id, inheritsFrom: parent }));
  }
  assert.strictEqual(findInstalledLoader(gameDir, '1.21.1', 'fabric'), 'fabric-loader-0.16.0-1.21.1');
  assert.strictEqual(findInstalledLoader(gameDir, '1.21.1', 'neoforge'), 'neoforge-21.1.77');
  assert.strictEqual(findInstalledLoader(gameDir, '1.20.1', 'forge'), '1.20.1-forge-47.3.0');
  assert.strictEqual(findInstalledLoader(gameDir, '1.21.1', 'forge'), null);
});

test('Download: Prüfsumme, Wiederholung, Überspringen vorhandener Dateien', async () => {
  const dir = tmp(), dest = path.join(dir, 'f.bin'), data = Buffer.from('inhalt');
  let n = 0;
  const flaky = async () => (++n < 3 ? { ok: false, status: 500 } : { ok: true, arrayBuffer: async () => data });
  assert.ok(await download('u', dest, { sha1: sha1(data), fetch: flaky }));
  assert.strictEqual(n, 3);
  assert.ok(!(await download('u', dest, { sha1: sha1(data), fetch: flaky })));
  await assert.rejects(download('u', path.join(dir, 'x'), { sha1: 'falsch', fetch: async () => ({ ok: true, arrayBuffer: async () => data }) }), /Prüfsumme/);
  assert.ok(!fs.existsSync(path.join(dir, 'x')));
});

test('ZIP lesen mit echter ZIP-Datei und Schutz vor ../', () => {
  const dir = tmp();
  fs.writeFileSync(path.join(dir, 'a.txt'), 'A'.repeat(1000));
  execFileSync('zip', ['-q', 'z.zip', 'a.txt'], { cwd: dir });
  const z = readZip(fs.readFileSync(path.join(dir, 'z.zip')));
  assert.strictEqual(z.get('a.txt').toString(), 'A'.repeat(1000));
  assert.strictEqual(z.get('nix'), null);
  assert.throws(() => readZip(Buffer.from('kein zip')), /ZIP/);
});

// --- Ende-zu-Ende: echtes Java startet ein selbst gebautes "Minecraft" ---
test('Installieren und Starten mit echtem Java (Fake-Server)', async (t) => {
  try { execFileSync('javac', ['-version'], { stdio: 'ignore' }); } catch { return t.skip('kein javac'); }
  const work = tmp();
  fs.writeFileSync(path.join(work, 'Main.java'),
    'public class Main { public static void main(String[] a) { System.out.println("ARGS=" + String.join("|", a)); System.out.println("LP=" + System.getProperty("java.library.path")); } }');
  execFileSync('javac', ['Main.java'], { cwd: work });
  execFileSync('zip', ['-q', 'client.jar', 'Main.class'], { cwd: work });
  fs.mkdirSync(path.join(work, 'n/META-INF'), { recursive: true });
  fs.writeFileSync(path.join(work, 'n/lwjgl.dll'), 'dll'); fs.writeFileSync(path.join(work, 'n/META-INF/x'), 'x');
  execFileSync('zip', ['-qr', '../natives.jar', '.'], { cwd: path.join(work, 'n') });

  const files = {};
  const put = (url, buf) => { files[url] = Buffer.isBuffer(buf) ? buf : Buffer.from(typeof buf === 'string' ? buf : JSON.stringify(buf)); return sha1(files[url]); };
  const hello = put('https://resources.download.minecraft.net/aa/' + sha1(Buffer.from('hello')), 'hello');
  files[`https://resources.download.minecraft.net/${hello.slice(0, 2)}/${hello}`] = Buffer.from('hello');
  const idxSha = put('https://fake/idx.json', { objects: { 'a.txt': { hash: hello, size: 5 } } });
  const jarSha = put('https://fake/client.jar', fs.readFileSync(path.join(work, 'client.jar')));
  const natSha = put('https://fake/natives.jar', fs.readFileSync(path.join(work, 'natives.jar')));
  const nat = { path: 'org/nat/1/nat-1-natives.jar', url: 'https://fake/natives.jar', sha1: natSha };
  const vSha = put('https://fake/9.9.9.json', {
    id: '9.9.9', type: 'release', mainClass: 'Main', assets: 'idx', assetIndex: { id: 'idx', url: 'https://fake/idx.json', sha1: idxSha },
    minecraftArguments: '--username ${auth_player_name} --accessToken ${auth_access_token} --version ${version_name}',
    downloads: { client: { url: 'https://fake/client.jar', sha1: jarSha } },
    libraries: [{ name: 'org:nat:1', natives: { windows: 'n', linux: 'n', osx: 'n' }, downloads: { classifiers: { n: nat } }, extract: { exclude: ['META-INF/'] } }],
  });
  put('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json', { versions: [{ id: '9.9.9', type: 'release', url: 'https://fake/9.9.9.json', sha1: vSha }] });
  const fetch = async (url) => (files[url] ? { ok: true, status: 200, json: async () => JSON.parse(files[url]), arrayBuffer: async () => files[url] } : { ok: false, status: 404 });

  const gameDir = path.join(work, 'game');
  const logs = [], stages = new Set();
  const exit = await new Promise((resolve, reject) => {
    play({ settings: { selectedVersion: '9.9.9', loader: 'vanilla', javaPath: '', ramMb: 1024, jvmArgs: '', width: 800, height: 600, fpsLimit: 90 },
      session: { token: 'GEHEIM-TOKEN', uuid: 'u', name: 'Steve' }, gameDir, fetch,
      onProgress: (p) => stages.add(p.stage), onLog: (l) => logs.push(l), onExit: resolve }).catch(reject);
  });
  assert.strictEqual(exit.code, 0);
  const text = logs.join('\n');
  assert.match(text, /ARGS=--username\|Steve\|--accessToken\|\*\*\*\|--version\|9\.9\.9/); // Token im Log geschwärzt
  assert.ok(!text.includes('GEHEIM-TOKEN'));
  assert.match(text, /LP=.*natives/);
  assert.ok(fs.existsSync(path.join(gameDir, 'versions/9.9.9/natives/lwjgl.dll')));
  assert.ok(!fs.existsSync(path.join(gameDir, 'versions/9.9.9/natives/x')));
  assert.ok(fs.existsSync(path.join(gameDir, 'assets/objects', hello.slice(0, 2), hello)));
  assert.match(fs.readFileSync(path.join(gameDir, 'instances/9.9.9-vanilla/options.txt'), 'utf8'), /maxFps:90/);
  assert.ok(stages.has('Bibliotheken') && stages.has('Assets'));
});
