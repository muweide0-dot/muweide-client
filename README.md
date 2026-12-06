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
- [x] Phase 2: Microsoft-Login (OAuth + PKCE, Xbox/XSTS/Minecraft, Besitzprüfung), Account Manager, Tokens verschlüsselt (Windows DPAPI via Electron safeStorage). Braucht eine eigene Azure-Client-ID, siehe unten
- [x] Phase 3: Vanilla, Fabric, Forge und NeoForge installieren und starten, RAM/JVM/Auflösung/FPS-Limit, Konsole, Absturzerkennung
- [ ] Phase 4: Mod Manager und Texture Packs
- [ ] Phase 5: PvP-Module und In-Game-GUI
- [ ] Phase 6: Updates und Performance
- [ ] Phase 7: Windows-Build und Abschlusstests

## Microsoft-Client-ID

Der Login braucht eine eigene (kostenlose) App-Registrierung:

1. Azure-Portal > Microsoft Entra ID > App-Registrierungen > Neue Registrierung
2. Kontotyp: "Nur persönliche Microsoft-Konten"
3. Plattform "Mobil- und Desktopanwendungen", Weiterleitungs-URI `http://localhost`
4. Anwendungs-(Client-)ID kopieren und in der App unter Accounts eintragen
5. Microsoft muss die App für Minecraft freigeben: https://aka.ms/AppRegInfo

## Getestet und nicht getestet

Automatisch getestet (`npm test`): Einstellungen, Login-Ablauf gegen einen Fake-Server, Account-Verwaltung, Download mit Prüfsummen, ZIP, Regeln/Bibliotheken/Vererbung, Startzeile, und ein kompletter Installations- und Startlauf mit echtem Java gegen ein selbst gebautes Mini-Minecraft.

Noch nie mit echten Servern ausgeführt (keine Internetverbindung in der Entwicklungsumgebung): der echte Microsoft-Login, Downloads von Mojang/Fabric/Forge/NeoForge, der Forge/NeoForge-Installer, die Oberfläche in Electron.
