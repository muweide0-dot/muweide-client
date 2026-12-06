# Muweide Client

Desktop-App (Electron) für den Muweide PvP Client mit Registrierung und Login.

## Starten

```
npm install
npm start
```

## Windows-Installer bauen

```
npm run build
```

Die `.exe` liegt danach in `dist/`.

## Stand

- Registrieren und Anmelden (Konten lokal, Passwörter mit scrypt gehasht)
- Startseite nach dem Login
- "Spielen" ist noch ein Platzhalter

## Nächste Schritte

- Minecraft starten (Microsoft-Login + Launcher-Bibliothek)
- Online-Konten über ein Backend statt lokaler Datei
