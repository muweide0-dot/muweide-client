// Minimaler ZIP-Leser (kein Zip64, keine Verschlüsselung): reicht für Mod-, Natives- und Resourcepack-Dateien.
const zlib = require('zlib');
const fs = require('fs');
const path = require('path');

function readZip(buf) {
  let i = buf.length - 22;
  while (i >= 0 && buf.readUInt32LE(i) !== 0x06054b50) i--;
  if (i < 0) throw new Error('Keine gültige ZIP-Datei');
  const count = buf.readUInt16LE(i + 10);
  let p = buf.readUInt32LE(i + 16);
  const entries = [];
  for (let n = 0; n < count; n++) {
    if (buf.readUInt32LE(p) !== 0x02014b50) throw new Error('Beschädigtes ZIP-Verzeichnis');
    const nameLen = buf.readUInt16LE(p + 28), extraLen = buf.readUInt16LE(p + 30), commentLen = buf.readUInt16LE(p + 32);
    entries.push({
      name: buf.toString('utf8', p + 46, p + 46 + nameLen),
      method: buf.readUInt16LE(p + 10), csize: buf.readUInt32LE(p + 20), size: buf.readUInt32LE(p + 24), lho: buf.readUInt32LE(p + 42),
    });
    p += 46 + nameLen + extraLen + commentLen;
  }
  const read = (e) => {
    const start = e.lho + 30 + buf.readUInt16LE(e.lho + 26) + buf.readUInt16LE(e.lho + 28);
    const data = buf.subarray(start, start + e.csize);
    if (e.method === 0) return data;
    if (e.method === 8) return zlib.inflateRawSync(data);
    throw new Error('Nicht unterstütztes ZIP-Format');
  };
  return { entries, read, get: (name) => { const e = entries.find((x) => x.name === name); return e ? read(e) : null; } };
}

// Entpackt alle Dateien (außer Verzeichnisse und `skip`-Treffer) nach dir; verhindert Pfade außerhalb von dir.
function extractZip(file, dir, skip = () => false) {
  const zip = readZip(fs.readFileSync(file));
  for (const e of zip.entries) {
    if (e.name.endsWith('/') || skip(e.name)) continue;
    const target = path.resolve(dir, e.name);
    if (!target.startsWith(path.resolve(dir) + path.sep)) throw new Error(`Unsicherer Pfad im Archiv: ${e.name}`);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.writeFileSync(target, zip.read(e));
  }
}

module.exports = { readZip, extractZip };
