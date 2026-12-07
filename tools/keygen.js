// Erzeugt ein Ed25519-Schlüsselpaar für Updates: update-private.pem (geheim halten!) und update-public.pem (in src/main/updatekey.js eintragen).
const crypto = require('crypto');
const fs = require('fs');
const { publicKey, privateKey } = crypto.generateKeyPairSync('ed25519');
fs.writeFileSync('update-private.pem', privateKey.export({ type: 'pkcs8', format: 'pem' }), { mode: 0o600 });
fs.writeFileSync('update-public.pem', publicKey.export({ type: 'spki', format: 'pem' }));
console.log('Fertig. Öffentlichen Schlüssel (update-public.pem) in src/main/updatekey.js eintragen. update-private.pem geheim halten.');
