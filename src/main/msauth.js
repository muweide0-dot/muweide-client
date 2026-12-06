// Microsoft-Login für Minecraft Java: OAuth Authorization Code Flow mit PKCE (öffentlicher Client, kein Secret)
// -> Xbox Live -> XSTS -> Minecraft Services. Tokens werden hier nie geloggt.
const http = require('http');
const crypto = require('crypto');

const AUTH = 'https://login.microsoftonline.com/consumers/oauth2/v2.0';
const SCOPE = 'XboxLive.signin offline_access';

class AuthError extends Error {}

const b64url = (buf) => buf.toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
function makePkce() {
  const verifier = b64url(crypto.randomBytes(32));
  return { verifier, challenge: b64url(crypto.createHash('sha256').update(verifier).digest()) };
}

const XSTS_ERRORS = {
  2148916233: 'Dieses Microsoft-Konto hat kein Xbox-Profil. Bitte zuerst auf xbox.com ein Profil anlegen.',
  2148916235: 'Xbox Live ist in deinem Land nicht verfügbar.',
  2148916236: 'Für dieses Konto ist eine Altersverifizierung nötig.',
  2148916237: 'Für dieses Konto ist eine Altersverifizierung nötig.',
  2148916238: 'Dieses Konto gehört einem Kind. Ein Erwachsener muss es in einer Xbox-Familiengruppe freigeben.',
};

function createAuth({ fetch = globalThis.fetch, clientId, openUrl, timeoutMs = 5 * 60 * 1000 }) {
  const request = async (url, opts, what) => {
    let res;
    try { res = await fetch(url, opts); } catch { throw new AuthError(`Keine Verbindung (${what}). Bitte Internet prüfen.`); }
    let body = null;
    try { body = await res.json(); } catch { /* leerer Body */ }
    return { res, body };
  };
  const postJson = (url, payload, what) => request(url, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Accept: 'application/json' }, body: JSON.stringify(payload),
  }, what);
  const form = (url, params, what) => request(url, {
    method: 'POST', headers: { 'Content-Type': 'application/x-www-form-urlencoded' }, body: new URLSearchParams(params).toString(),
  }, what);

  async function tokenRequest(params) {
    const { res, body } = await form(`${AUTH}/token`, { client_id: clientId, scope: SCOPE, ...params }, 'Microsoft');
    if (!res.ok || !body?.access_token) {
      const code = body?.error;
      if (code === 'invalid_grant') throw new AuthError('Die Anmeldung ist abgelaufen. Bitte Konto neu hinzufügen.');
      throw new AuthError(`Microsoft-Anmeldung fehlgeschlagen${code ? ` (${code})` : ''}.`);
    }
    return body;
  }

  // Xbox Live -> XSTS -> Minecraft -> Besitz prüfen -> Profil
  async function minecraftLogin(ms) {
    const xbl = await postJson('https://user.auth.xboxlive.com/user/authenticate', {
      Properties: { AuthMethod: 'RPS', SiteName: 'user.auth.xboxlive.com', RpsTicket: `d=${ms.access_token}` },
      RelyingParty: 'http://auth.xboxlive.com', TokenType: 'JWT',
    }, 'Xbox Live');
    if (!xbl.res.ok || !xbl.body?.Token) throw new AuthError('Xbox-Live-Anmeldung fehlgeschlagen.');
    const uhs = xbl.body.DisplayClaims?.xui?.[0]?.uhs;

    const xsts = await postJson('https://xsts.auth.xboxlive.com/xsts/authorize', {
      Properties: { SandboxId: 'RETAIL', UserTokens: [xbl.body.Token] },
      RelyingParty: 'rp://api.minecraftservices.com/', TokenType: 'JWT',
    }, 'XSTS');
    if (!xsts.res.ok || !xsts.body?.Token) {
      throw new AuthError(XSTS_ERRORS[xsts.body?.XErr] || 'Xbox-Berechtigung (XSTS) fehlgeschlagen.');
    }

    const mc = await postJson('https://api.minecraftservices.com/authentication/login_with_xbox',
      { identityToken: `XBL3.0 x=${uhs};${xsts.body.Token}` }, 'Minecraft');
    if (!mc.res.ok || !mc.body?.access_token) throw new AuthError('Minecraft-Anmeldung fehlgeschlagen.');
    const mcToken = mc.body.access_token;
    const bearer = { headers: { Authorization: `Bearer ${mcToken}` } };

    const ent = await request('https://api.minecraftservices.com/entitlements/mcstore', bearer, 'Minecraft');
    if (!ent.res.ok) throw new AuthError('Minecraft-Besitz konnte nicht geprüft werden.');
    const owns = (ent.body?.items || []).some((i) => ['game_minecraft', 'product_minecraft'].includes(i.name));
    if (!owns) throw new AuthError('Auf diesem Konto wurde keine Minecraft Java Edition gefunden.');

    const prof = await request('https://api.minecraftservices.com/minecraft/profile', bearer, 'Minecraft');
    if (prof.res.status === 404) throw new AuthError('Dieses Konto hat noch kein Minecraft-Java-Profil.');
    if (!prof.res.ok || !prof.body?.id) throw new AuthError('Minecraft-Profil konnte nicht geladen werden.');
    const skin = (prof.body.skins || []).find((s) => s.state === 'ACTIVE') || prof.body.skins?.[0];

    return {
      msRefresh: ms.refresh_token,
      mcToken,
      mcExpires: Date.now() + (mc.body.expires_in || 86400) * 1000,
      profile: { id: prof.body.id, name: prof.body.name, skinUrl: skin?.url || '' },
    };
  }

  function waitForCode(state, challenge) {
    return new Promise((resolve, reject) => {
      let redirect;
      const server = http.createServer((req, res) => {
        const q = new URL(req.url, 'http://localhost').searchParams;
        if (!q.has('code') && !q.has('error')) { res.writeHead(404).end(); return; }
        const fail = q.get('error') || q.get('state') !== state;
        res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
        res.end(`<body style="background:#08080D;color:#fff;font-family:sans-serif;text-align:center;padding-top:80px">${
          fail ? 'Anmeldung fehlgeschlagen.' : 'Angemeldet! Du kannst dieses Fenster schließen.'}</body>`);
        clearTimeout(timer); server.close();
        if (q.get('error')) reject(new AuthError('Die Anmeldung wurde abgebrochen.'));
        else if (q.get('state') !== state) reject(new AuthError('Ungültige Antwort von Microsoft (state).'));
        else resolve({ code: q.get('code'), redirect });
      });
      const timer = setTimeout(() => { server.close(); reject(new AuthError('Zeitüberschreitung bei der Anmeldung.')); }, timeoutMs);
      server.on('error', () => { clearTimeout(timer); reject(new AuthError('Lokaler Anmeldeserver konnte nicht starten.')); });
      server.listen(0, () => {
        redirect = `http://localhost:${server.address().port}`;
        const url = `${AUTH}/authorize?` + new URLSearchParams({
          client_id: clientId, response_type: 'code', redirect_uri: redirect, scope: SCOPE,
          state, code_challenge: challenge, code_challenge_method: 'S256', prompt: 'select_account',
        });
        openUrl(url);
      });
    });
  }

  return {
    async login() {
      if (!clientId) throw new AuthError('Keine Microsoft-Client-ID eingetragen (Einstellungen > Accounts).');
      const { verifier, challenge } = makePkce();
      const state = b64url(crypto.randomBytes(16));
      const { code, redirect } = await waitForCode(state, challenge);
      const ms = await tokenRequest({ grant_type: 'authorization_code', code, redirect_uri: redirect, code_verifier: verifier });
      return minecraftLogin(ms);
    },
    async refresh(refreshToken) {
      const ms = await tokenRequest({ grant_type: 'refresh_token', refresh_token: refreshToken });
      return minecraftLogin(ms);
    },
  };
}

module.exports = { createAuth, makePkce, AuthError };
