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

Auf Windows: `npm install` und `npm run build`, der Installer liegt dann in `dist/`.
Ohne Windows-Rechner: den Workflow "Build" unter GitHub > Actions starten, der Installer steht dort als Artifact bereit.
Zum Starten ohne Bauen: `start.bat` doppelklicken.

## Fortschritt

- [x] Phase 1: Design, Einstellungen, Versionsliste
- [x] Phase 2: Microsoft-Login (OAuth + PKCE, Xbox/XSTS/Minecraft, Besitzprüfung), Account Manager, Tokens verschlüsselt (Windows DPAPI)
- [x] Phase 3: Vanilla, Fabric, Forge und NeoForge installieren und starten, RAM/JVM/Auflösung/FPS-Limit, Konsole, Absturzerkennung
- [x] Phase 4: Mod Manager (Modrinth, CurseForge, Konfliktprüfung), Texture Packs, MUWEIDE PvP Default Pack
- [x] Phase 5: Modulsystem im Launcher (17 Module, Einstellungen, Speicherung). Spiel-Mod (Fabric 1.21.x) siehe `client-mod/`, **noch nicht kompiliert**
- [x] Phase 6: Signierte Updates (Ed25519, SHA-256, Rollback-Erkennung). Brauchen einen eigenen Schlüssel, siehe unten
- [~] Phase 7: Windows-Build läuft über GitHub Actions (`.github/workflows/build.yml`), wurde noch nicht ausgeführt

## Nicht umgesetzt

Hit-Farbe, Motion Blur, Nametags, FPS-Optimierungen (brauchen Eingriffe in den Spielcode oder Shader). Für mehr FPS: Sodium und Lithium über die Mod-Seite installieren. Die Spiel-Module laufen nur mit Fabric auf Minecraft 1.21.x. Die Seiten General/Minecraft/Launcher/Graphics/Performance/Modules/Accounts/Updates sind in eine Einstellungsseite plus Accounts- und Modulseite zusammengefasst. Es gibt keine eigene Updates-Seite, nur ein Hinweisbanner und einen Knopf in den Einstellungen.

## Updates einrichten

1. `node tools/keygen.js` erzeugt `update-private.pem` (geheim halten, steht in `.gitignore`) und `update-public.pem`
2. Inhalt von `update-public.pem` in `src/main/updatekey.js` bei `PUBLIC_KEY` eintragen
3. Nach `npm run build`: `node tools/sign-update.js dist/MUWEIDE-CLIENT-Setup-X.Y.Z.exe X.Y.Z <Download-URL>`
4. Installer, `update.json` und `update.json.sig` in einem GitHub-Release hochladen

Ohne Schlüssel sind Updates ausgeschaltet. Das Repository muss für Updates öffentlich sein (oder `MANIFEST_URL` zeigt auf einen anderen Host aus der Erlaubnisliste in `src/main/updater.js`).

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
