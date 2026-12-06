# MUWEIDE CLIENT

Minecraft Java PvP Client mit eigenem Launcher für Windows 10/11.

## Technik

Electron mit reinem HTML/CSS/JS, ohne Build-Schritt. Gewählt statt Tauri/React, weil Launcher-Bibliotheken für Minecraft (Microsoft-Login, Installation von Fabric/Forge) in Node verfügbar sind und es keine zweite Sprache im Projekt braucht.

## Starten

```
npm install
npm start
```

## Tests

```
npm test
```

## Windows-Installer bauen

```
npm run build
```

Die `.exe` liegt danach in `dist/`.

## Fortschritt

Phase 1: Projektstruktur, Design und Launcher-Grundlage

- [x] Design (Farben, Glow, Animationen)
- [x] Einstellungen: Sprache, RAM, Spielverzeichnis, Animationen (gespeichert, geprüft, getestet)
- [x] Versionsliste aus dem offiziellen Mojang-Manifest (1.8.9, 1.12.2, 1.16.5, 1.20.1, 1.21.x), Auswahl wird gespeichert
- [ ] Phase 2: Microsoft-Login und Account Manager
- [ ] Phase 3: Minecraft installieren und starten
- [ ] Phase 4: Mod Manager und Texture Packs
- [ ] Phase 5: PvP-Module und In-Game-GUI
- [ ] Phase 6: Updates und Performance
- [ ] Phase 7: Windows-Build und Abschlusstests
