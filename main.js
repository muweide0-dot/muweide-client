const { app, BrowserWindow, ipcMain } = require('electron');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

// shortcut: Accounts liegen lokal in einer JSON-Datei, bei echtem Online-Login durch Backend ersetzen
const usersFile = () => path.join(app.getPath('userData'), 'users.json');
const readUsers = () => {
  try { return JSON.parse(fs.readFileSync(usersFile(), 'utf8')); } catch { return {}; }
};
const hash = (pw, salt) => crypto.scryptSync(pw, salt, 32).toString('hex');

ipcMain.handle('register', (_e, name, pw) => {
  name = String(name || '').trim();
  if (!/^\w{3,16}$/.test(name)) return { ok: false, error: 'Name: 3-16 Zeichen (Buchstaben, Zahlen, _)' };
  if (String(pw || '').length < 6) return { ok: false, error: 'Passwort: mindestens 6 Zeichen' };
  const users = readUsers();
  if (users[name.toLowerCase()]) return { ok: false, error: 'Name ist schon vergeben' };
  const salt = crypto.randomBytes(16).toString('hex');
  users[name.toLowerCase()] = { name, salt, hash: hash(pw, salt) };
  fs.writeFileSync(usersFile(), JSON.stringify(users));
  return { ok: true, name };
});

ipcMain.handle('login', (_e, name, pw) => {
  const u = readUsers()[String(name || '').trim().toLowerCase()];
  if (!u || !crypto.timingSafeEqual(Buffer.from(hash(String(pw || ''), u.salt), 'hex'), Buffer.from(u.hash, 'hex')))
    return { ok: false, error: 'Name oder Passwort falsch' };
  return { ok: true, name: u.name };
});

app.whenReady().then(() => {
  const win = new BrowserWindow({
    width: 960, height: 600, resizable: false, autoHideMenuBar: true,
    backgroundColor: '#0f1115', title: 'Muweide Client',
    webPreferences: { preload: path.join(__dirname, 'preload.js'), contextIsolation: true },
  });
  win.loadFile('index.html');
});

app.on('window-all-closed', () => app.quit());
