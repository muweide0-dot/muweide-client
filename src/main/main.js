const { app, BrowserWindow, ipcMain, dialog, safeStorage, shell } = require('electron');
const path = require('path');
const { createStore } = require('./settings');
const { fetchVersions } = require('./versions');
const { createAuth } = require('./msauth');
const { createAccounts } = require('./accounts');
const { play, instanceDir } = require('./launcher');
const { spawn } = require('child_process');
const updater = require('./updater');
const { PUBLIC_KEY, MANIFEST_URL } = require('./updatekey');
const { createModuleStore, MODULES, CATEGORIES, NOT_IMPLEMENTED } = require('./modules');
const { listMods, toggleMod, removeMod } = require('./mods');
const { modrinth, curseforge } = require('./modsources');
const { listPacks, importPack, togglePack, removePack, ensureDefaultPack } = require('./packs');

let win, store, accounts, moduleStore, busy = false, game = null;

const gameDir = () => store.get().gameDir || path.join(app.getPath('appData'), '.muweide');
const send = (channel, data) => { if (win && !win.isDestroyed()) win.webContents.send(channel, data); };
const makeAuth = () => createAuth({ clientId: store.get().msClientId, openUrl: (u) => shell.openExternal(u) });

const cipher = {
  encrypt(s) {
    if (!safeStorage.isEncryptionAvailable()) throw new Error('Sichere Speicherung ist auf diesem System nicht verfügbar.');
    return safeStorage.encryptString(s).toString('base64');
  },
  decrypt: (s) => safeStorage.decryptString(Buffer.from(s, 'base64')),
};

// Alle Handler liefern { ok: true, ... } oder { ok: false, error } mit verständlicher Meldung
const handle = (channel, fn) => ipcMain.handle(channel, async (e, ...args) => {
  try { return { ok: true, ...(await fn(...args, e)) }; } catch (err) { return { ok: false, error: err.message }; }
});

ipcMain.handle('settings:get', () => store.get());
ipcMain.handle('settings:update', (_e, patch) => store.update(patch));
ipcMain.handle('versions:list', () => fetchVersions());
ipcMain.handle('dialog:pickDir', async (e) => {
  const res = await dialog.showOpenDialog(BrowserWindow.fromWebContents(e.sender), { properties: ['openDirectory', 'createDirectory'] });
  return res.canceled ? null : res.filePaths[0];
});
ipcMain.handle('app:info', () => ({ version: app.getVersion(), gameDir: gameDir(), defaultGameDir: path.join(app.getPath('appData'), '.muweide') }));

ipcMain.handle('accounts:list', () => accounts.list());
handle('accounts:login', async () => ({ account: accounts.add(await makeAuth().login()) }));
handle('accounts:remove', (id) => { accounts.remove(id); return {}; });
handle('accounts:activate', (id) => ({ changed: accounts.setActive(id) }));

handle('game:play', async () => {
  if (busy) throw new Error('Minecraft läuft bereits oder wird gerade installiert.');
  const id = accounts.activeId();
  if (!id) throw new Error('Bitte zuerst einen Account hinzufügen.');
  busy = true;
  try {
    const session = await accounts.getSession(id, makeAuth());
    game = await play({
      settings: store.get(), session, gameDir: gameDir(), modules: moduleStore,
      ingameJar: path.join(process.resourcesPath || '', 'muweide-ingame.jar'),
      onProgress: (p) => send('game:progress', p),
      onLog: (line) => send('game:log', line),
      onExit: (r) => { busy = false; game = null; send('game:exit', r); },
    });
  } catch (e) { busy = false; throw e; }
  return {};
});
ipcMain.handle('modules:get', () => ({ values: moduleStore.get(), defs: MODULES, categories: CATEGORIES, notImplemented: NOT_IMPLEMENTED }));
ipcMain.handle('modules:update', (_e, patch) => moduleStore.update(patch));
ipcMain.handle('modules:reset', (_e, id) => moduleStore.reset(id));
const updatesDir = () => path.join(app.getPath('userData'), 'updates');
let startupUpdate = { result: 'none' }, pendingUpdate = null;
ipcMain.handle('update:startup', () => startupUpdate);
handle('update:check', async () => {
  if (!app.isPackaged && !process.env.MUWEIDE_UPDATE_TEST) return { available: false, dev: true };
  const r = await updater.checkForUpdate({ manifestUrl: MANIFEST_URL, publicKey: PUBLIC_KEY, currentVersion: app.getVersion() });
  pendingUpdate = r.available ? r.manifest : null;
  return r.available ? { available: true, version: r.manifest.version } : { available: false };
});
handle('update:install', async () => {
  if (!pendingUpdate) throw new Error('Kein Update ausgewählt. Bitte zuerst nach Updates suchen.');
  if (busy) throw new Error('Bitte erst Minecraft beenden.');
  const file = await updater.downloadUpdate({ manifest: pendingUpdate, dir: updatesDir() }); // wirft bei falscher Prüfsumme, nichts wird installiert
  updater.markInstalling(updatesDir(), app.getVersion(), pendingUpdate.version);
  spawn(file, [], { detached: true, stdio: 'ignore' }).unref();
  setTimeout(() => app.quit(), 500);
  return {};
});
ipcMain.handle('game:stop', () => { if (game) game.kill(); });

// ---- Mods und Texture Packs (pro Version/Loader-Instanz) ----
const inst = () => { const s = store.get(); return { s, dir: instanceDir(gameDir(), s.selectedVersion, s.loader) }; };
const ctx = () => { const { s, dir } = inst(); return { s, dir, mods: path.join(dir, 'mods'), packs: path.join(dir, 'resourcepacks'), opts: { mc: s.selectedVersion, loader: s.loader } }; };
const needLoader = (s) => { if (s.loader === 'vanilla') throw new Error('Mods brauchen Fabric, Forge oder NeoForge. Bitte unter Versionen einen Loader wählen.'); };

handle('mods:list', () => { const c = ctx(); return { mods: listMods(c.mods, c.opts), vanilla: c.s.loader === 'vanilla' }; });
handle('mods:toggle', (file) => { toggleMod(ctx().mods, file); return {}; });
handle('mods:remove', (file) => { removeMod(ctx().mods, file); return {}; });
handle('mods:search', async (source, query) => {
  const c = ctx(); needLoader(c.s);
  return { hits: source === 'curseforge' ? await curseforge.search(query, { ...c.opts, key: c.s.curseforgeKey }) : await modrinth.search(query, c.opts) };
});
handle('mods:install', async (source, id) => {
  const c = ctx(); needLoader(c.s);
  const files = source === 'curseforge' ? await curseforge.install(id, c.mods, { ...c.opts, key: c.s.curseforgeKey }) : await modrinth.install(id, c.mods, c.opts);
  return { files };
});
handle('packs:list', () => { const c = ctx(); ensureDefaultPack(c.packs, c.opts.mc); return { packs: listPacks(c.packs, c.dir, c.opts.mc) }; });
handle('packs:toggle', (file, on) => { const c = ctx(); togglePack(c.dir, file, c.opts.mc, !!on); return {}; });
handle('packs:remove', (file) => { const c = ctx(); removePack(c.packs, c.dir, file, c.opts.mc); return {}; });
handle('packs:import', async (_a, e) => {
  const res = await dialog.showOpenDialog(BrowserWindow.fromWebContents(e.sender), { filters: [{ name: 'Resource Pack', extensions: ['zip'] }], properties: ['openFile'] });
  if (res.canceled) return { canceled: true };
  return { file: importPack(res.filePaths[0], ctx().packs) };
});

app.whenReady().then(() => {
  store = createStore(path.join(app.getPath('userData'), 'settings.json'));
  startupUpdate = updater.reconcile(updatesDir(), app.getVersion());
  moduleStore = createModuleStore(path.join(app.getPath('userData'), 'modules.json'));
  accounts = createAccounts(path.join(app.getPath('userData'), 'accounts.json'), cipher);
  win = new BrowserWindow({
    width: 1100, height: 700, minWidth: 940, minHeight: 600, autoHideMenuBar: true,
    backgroundColor: '#08080D', title: 'MUWEIDE CLIENT',
    webPreferences: { preload: path.join(__dirname, '..', 'preload.js'), contextIsolation: true, sandbox: true },
  });
  win.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
});

app.on('window-all-closed', () => app.quit());
