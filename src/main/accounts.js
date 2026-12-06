// Mehrere Minecraft-Accounts. Tokens werden nur verschlüsselt (Electron safeStorage / Windows DPAPI) gespeichert.
const fs = require('fs');
const path = require('path');

// cipher = { encrypt(string) -> string, decrypt(string) -> string }
function createAccounts(file, cipher) {
  let db = { activeId: null, accounts: [] };
  try { db = JSON.parse(fs.readFileSync(file, 'utf8')); } catch { /* noch keine Accounts */ }

  const save = () => {
    fs.mkdirSync(path.dirname(file), { recursive: true });
    const tmp = file + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(db));
    fs.renameSync(tmp, file);
  };
  const find = (id) => db.accounts.find((a) => a.id === id);
  const view = (a) => ({ id: a.id, name: a.name, skinUrl: a.skinUrl, active: a.id === db.activeId, status: a.status });

  return {
    list: () => db.accounts.map(view),
    activeId: () => db.activeId,

    // result kommt von msauth.login()/refresh()
    add(result) {
      const { profile } = result;
      const entry = {
        id: profile.id, name: profile.name, skinUrl: profile.skinUrl, status: 'ok',
        msRefresh: cipher.encrypt(result.msRefresh), mcToken: cipher.encrypt(result.mcToken), mcExpires: result.mcExpires,
      };
      const i = db.accounts.findIndex((a) => a.id === entry.id);
      if (i >= 0) db.accounts[i] = entry; else db.accounts.push(entry);
      db.activeId = entry.id;
      save();
      return view(entry);
    },

    remove(id) {
      db.accounts = db.accounts.filter((a) => a.id !== id);
      if (db.activeId === id) db.activeId = db.accounts[0]?.id || null;
      save();
    },

    setActive(id) {
      if (!find(id)) return false;
      db.activeId = id; save(); return true;
    },

    // Liefert ein gültiges Minecraft-Token; erneuert es bei Bedarf über den Refresh-Token.
    async getSession(id, auth) {
      const a = find(id);
      if (!a) throw new Error('Account nicht gefunden.');
      if (a.mcExpires - Date.now() > 60_000) return { token: cipher.decrypt(a.mcToken), uuid: a.id, name: a.name };
      try {
        const r = await auth.refresh(cipher.decrypt(a.msRefresh));
        const prev = db.activeId;
        this.add(r);
        db.activeId = prev; // Refresh ändert den aktiven Account nicht
        save();
        return { token: r.mcToken, uuid: r.profile.id, name: r.profile.name };
      } catch (e) {
        a.status = 'expired'; save();
        throw e;
      }
    },
  };
}

module.exports = { createAccounts };
