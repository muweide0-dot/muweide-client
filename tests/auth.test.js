const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const crypto = require('crypto');
const { createAuth, makePkce, AuthError } = require('../src/main/msauth');
const { createAccounts } = require('../src/main/accounts');

const real = globalThis.fetch;
const json = (status, body) => ({ ok: status < 400, status, json: async () => body });

// Fake-Server für alle Microsoft/Xbox/Minecraft-Endpunkte
function fakeFetch(over = {}) {
  const calls = [];
  const f = async (url, opts = {}) => {
    calls.push({ url: String(url), opts });
    const u = String(url);
    for (const [part, fn] of Object.entries(over)) if (u.includes(part)) return fn(opts);
    if (u.includes('/token')) return json(200, { access_token: 'ms-at', refresh_token: 'ms-rt' });
    if (u.includes('user/authenticate')) return json(200, { Token: 'xbl', DisplayClaims: { xui: [{ uhs: 'uhs1' }] } });
    if (u.includes('xsts/authorize')) return json(200, { Token: 'xsts' });
    if (u.includes('login_with_xbox')) return json(200, { access_token: 'mc-at', expires_in: 86400 });
    if (u.includes('entitlements')) return json(200, { items: [{ name: 'game_minecraft' }] });
    if (u.includes('minecraft/profile')) return json(200, { id: 'uuid-1', name: 'Steve', skins: [{ state: 'ACTIVE', url: 'https://textures.minecraft.net/x' }] });
    throw new Error('unerwartet: ' + u);
  };
  f.calls = calls;
  return f;
}

// "Browser": ruft die Redirect-URL mit dem übergebenen state auf
const browser = (extra = '') => (url) => {
  const u = new URL(url);
  setTimeout(() => real(`${u.searchParams.get('redirect_uri')}/?code=abc&state=${u.searchParams.get('state')}${extra}`), 20);
};

test('PKCE: Challenge ist SHA-256 des Verifiers', () => {
  const { verifier, challenge } = makePkce();
  assert.strictEqual(challenge, crypto.createHash('sha256').update(verifier).digest('base64url'));
});

test('Kompletter Login liefert Profil, Skin und Tokens', async () => {
  const f = fakeFetch();
  let authUrl;
  const auth = createAuth({ fetch: f, clientId: 'cid', openUrl: (u) => { authUrl = new URL(u); browser()(u); } });
  const r = await auth.login();
  assert.deepStrictEqual(r.profile, { id: 'uuid-1', name: 'Steve', skinUrl: 'https://textures.minecraft.net/x' });
  assert.strictEqual(r.mcToken, 'mc-at');
  assert.strictEqual(r.msRefresh, 'ms-rt');
  assert.strictEqual(authUrl.searchParams.get('code_challenge_method'), 'S256');
  const tokenCall = f.calls.find((c) => c.url.includes('/token'));
  assert.match(tokenCall.opts.body, /code_verifier=/);
  assert.ok(!tokenCall.opts.body.includes('client_secret'));
});

test('Login ohne Client-ID gibt verständlichen Fehler', async () => {
  const auth = createAuth({ fetch: fakeFetch(), clientId: '', openUrl: () => {} });
  await assert.rejects(auth.login(), /Client-ID/);
});

test('Falscher state wird abgelehnt', async () => {
  const auth = createAuth({ fetch: fakeFetch(), clientId: 'cid', openUrl: (u) => {
    const p = new URL(u).searchParams;
    setTimeout(() => real(`${p.get('redirect_uri')}/?code=abc&state=falsch`), 20);
  } });
  await assert.rejects(auth.login(), /state/);
});

test('Abbruch im Browser', async () => {
  const auth = createAuth({ fetch: fakeFetch(), clientId: 'cid', openUrl: (u) => {
    const p = new URL(u).searchParams;
    setTimeout(() => real(`${p.get('redirect_uri')}/?error=access_denied`), 20);
  } });
  await assert.rejects(auth.login(), /abgebrochen/);
});

test('Konto ohne Minecraft Java wird abgelehnt', async () => {
  const f = fakeFetch({ entitlements: () => json(200, { items: [] }) });
  const auth = createAuth({ fetch: f, clientId: 'cid', openUrl: browser() });
  await assert.rejects(auth.login(), /keine Minecraft Java Edition/);
});

test('Kein Profil (404) wird erkannt', async () => {
  const f = fakeFetch({ 'minecraft/profile': () => json(404, {}) });
  const auth = createAuth({ fetch: f, clientId: 'cid', openUrl: browser() });
  await assert.rejects(auth.login(), /noch kein Minecraft-Java-Profil/);
});

test('XSTS-Kinderkonto-Fehler wird verständlich gemeldet', async () => {
  const f = fakeFetch({ 'xsts/authorize': () => json(401, { XErr: 2148916238 }) });
  const auth = createAuth({ fetch: f, clientId: 'cid', openUrl: browser() });
  await assert.rejects(auth.login(), /Kind/);
});

test('Netzwerkfehler wird verständlich gemeldet', async () => {
  const f = async () => { throw new Error('ENOTFOUND'); };
  const auth = createAuth({ fetch: f, clientId: 'cid', openUrl: browser() });
  await assert.rejects(auth.login(), (e) => e instanceof AuthError && /Verbindung/.test(e.message));
});

// --- Account Manager ---
const cipher = { encrypt: (s) => 'enc:' + Buffer.from(s).toString('base64'), decrypt: (s) => Buffer.from(s.slice(4), 'base64').toString() };
const tmp = () => path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'muweide-')), 'accounts.json');
const result = (id, name, exp = Date.now() + 3600e3) => ({ msRefresh: 'rt-' + id, mcToken: 'tok-' + id, mcExpires: exp, profile: { id, name, skinUrl: 'u' } });

test('Accounts: hinzufügen, wechseln, entfernen', () => {
  const a = createAccounts(tmp(), cipher);
  a.add(result('1', 'Alex'));
  a.add(result('2', 'Steve'));
  assert.strictEqual(a.activeId(), '2');
  assert.ok(a.setActive('1'));
  assert.deepStrictEqual(a.list().map((x) => [x.name, x.active]), [['Alex', true], ['Steve', false]]);
  assert.ok(!a.setActive('nope'));
  a.remove('1');
  assert.strictEqual(a.activeId(), '2');
  assert.strictEqual(a.list().length, 1);
});

test('Accounts: Tokens liegen nie im Klartext auf der Platte und nicht in list()', () => {
  const file = tmp();
  const a = createAccounts(file, cipher);
  a.add(result('1', 'Alex'));
  const raw = fs.readFileSync(file, 'utf8');
  assert.ok(!raw.includes('tok-1') && !raw.includes('rt-1'));
  assert.ok(!JSON.stringify(a.list()).includes('tok-1'));
  assert.strictEqual(createAccounts(file, cipher).list()[0].name, 'Alex');
});

test('Accounts: abgelaufenes Token wird per Refresh erneuert, aktiver Account bleibt', async () => {
  const a = createAccounts(tmp(), cipher);
  a.add(result('1', 'Alex', Date.now() - 1000));
  a.add(result('2', 'Steve'));
  let used;
  const auth = { refresh: async (rt) => { used = rt; return result('1', 'Alex', Date.now() + 3600e3); } };
  const s = await a.getSession('1', auth);
  assert.strictEqual(used, 'rt-1');
  assert.strictEqual(s.token, 'tok-1');
  assert.strictEqual(a.activeId(), '2');
});

test('Accounts: fehlgeschlagener Refresh markiert Account als abgelaufen', async () => {
  const a = createAccounts(tmp(), cipher);
  a.add(result('1', 'Alex', Date.now() - 1000));
  await assert.rejects(a.getSession('1', { refresh: async () => { throw new AuthError('weg'); } }), /weg/);
  assert.strictEqual(a.list()[0].status, 'expired');
});
