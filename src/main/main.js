const { app, BrowserWindow, ipcMain, dialog, safeStorage, shell } = require('electron');
const path = require('path');
const { createStore } = require('./settings');
const { fetchVersions } = require('./versions');
const { createAuth } = require('./msauth');
const { createAccounts } = require('./accounts');
const { play } = require('./launcher');

let win, store, accounts, busy = false, game = null;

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
      settings: store.get(), session, gameDir: gameDir(),
      onProgress: (p) => send('game:progress', p),
      onLog: (line) => send('game:log', line),
      onExit: (r) => { busy = false; game = null; send('game:exit', r); },
    });
  } catch (e) { busy = false; throw e; }
  return {};
});
ipcMain.handle('game:stop', () => { if (game) game.kill(); });

app.whenReady().then(() => {
  store = createStore(path.join(app.getPath('userData'), 'settings.json'));
  accounts = createAccounts(path.join(app.getPath('userData'), 'accounts.json'), cipher);
  win = new BrowserWindow({
    width: 1100, height: 700, minWidth: 940, minHeight: 600, autoHideMenuBar: true,
    backgroundColor: '#08080D', title: 'MUWEIDE CLIENT',
    webPreferences: { preload: path.join(__dirname, '..', 'preload.js'), contextIsolation: true, sandbox: true },
  });
  win.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
});

app.on('window-all-closed', () => app.quit());
