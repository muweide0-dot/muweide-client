const { app, BrowserWindow, ipcMain, dialog } = require('electron');
const path = require('path');
const { createStore } = require('./settings');
const { fetchVersions } = require('./versions');

let store;

ipcMain.handle('settings:get', () => store.get());
ipcMain.handle('settings:update', (_e, patch) => store.update(patch));
ipcMain.handle('versions:list', () => fetchVersions());
ipcMain.handle('dialog:pickDir', async (e) => {
  const res = await dialog.showOpenDialog(BrowserWindow.fromWebContents(e.sender), { properties: ['openDirectory', 'createDirectory'] });
  return res.canceled ? null : res.filePaths[0];
});
ipcMain.handle('app:info', () => ({
  version: app.getVersion(),
  defaultGameDir: path.join(app.getPath('appData'), '.muweide'),
}));

app.whenReady().then(() => {
  store = createStore(path.join(app.getPath('userData'), 'settings.json'));
  const win = new BrowserWindow({
    width: 1100, height: 680, minWidth: 900, minHeight: 560, autoHideMenuBar: true,
    backgroundColor: '#08080D', title: 'MUWEIDE CLIENT',
    webPreferences: { preload: path.join(__dirname, '..', 'preload.js'), contextIsolation: true, sandbox: true },
  });
  win.loadFile(path.join(__dirname, '..', 'renderer', 'index.html'));
});

app.on('window-all-closed', () => app.quit());
