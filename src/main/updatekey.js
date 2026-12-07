// Öffentlicher Ed25519-Schlüssel (PEM), mit dem Updates geprüft werden.
// Erzeugen mit: node tools/keygen.js   (den privaten Schlüssel NIE einchecken)
// Leer lassen = Updates sind ausgeschaltet.
module.exports = {
  PUBLIC_KEY: '',
  MANIFEST_URL: 'https://github.com/muweide0-dot/muweide-client/releases/latest/download/update.json',
};
