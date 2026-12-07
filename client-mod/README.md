# MUWEIDE In-Game-Mod

Fabric-Mod für Minecraft 1.21.1 mit den PvP-Modulen und dem Menü im Spiel (Rechts-Shift).
Es sind nur Anzeige- und Komfortfunktionen, nichts greift in Treffer, Zielen oder Bewegung ein.

## Bauen

```
cd client-mod
gradle build
```

Die Datei `build/libs/muweide-ingame-0.1.0.jar` nach `resources/muweide-ingame.jar` im Projekt kopieren
(`npm run build` nimmt sie von dort mit). Der Launcher legt sie beim Start automatisch in den Mods-Ordner,
wenn Fabric und Minecraft 1.21.x gewählt sind, und schreibt vorher `config/muweide.json` aus den Launcher-Einstellungen.

## Stand

Der Quellcode ist geschrieben, wurde aber noch NICHT kompiliert oder gestartet (die Entwicklungsumgebung hatte keinen
Zugriff auf die Minecraft-/Fabric-Bibliotheken). Beim ersten Bauen können Fehler durch geänderte Mapping-Namen auftreten.
