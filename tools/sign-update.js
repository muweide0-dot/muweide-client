// Verwendung: node tools/sign-update.js <installer.exe> <version> <download-url> [private.pem]
// Schreibt update.json und update.json.sig neben den Installer. Beide zusammen mit dem Installer im GitHub-Release hochladen.
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');
const [, , installer, version, url, keyFile = 'update-private.pem'] = process.argv;
if (!installer || !version || !url) { console.error('Verwendung: node tools/sign-update.js <installer.exe> <version> <download-url> [private.pem]'); process.exit(1); }
const bytes = fs.readFileSync(installer);
const manifest = Buffer.from(JSON.stringify({ version, url, sha256: crypto.createHash('sha256').update(bytes).digest('hex'), size: bytes.length }));
const sig = crypto.sign(null, manifest, fs.readFileSync(keyFile, 'utf8'));
const dir = path.dirname(installer);
fs.writeFileSync(path.join(dir, 'update.json'), manifest);
fs.writeFileSync(path.join(dir, 'update.json.sig'), sig);
console.log('Geschrieben:', path.join(dir, 'update.json'), 'und .sig');
