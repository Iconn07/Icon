# Icon

Clientseitige Fabric-Mod (Minecraft 1.21.11) plus Paper-Plugin "IconLab". Antworten auf Deutsch, Nutzer ist Anfänger (Windows 11, Modrinth).

## Aufbau
- `mod/` Fabric-Mod, Paket `dev.icon`: `core`, `module`, `setting`, `config`, `gui`, `hud`, `render`, `net`, `mixin`.
- `mod/src/gametest/` Client-GameTests (Screenshots unter `mod/build/run/clientGameTest/screenshots`).
- `plugin/` Paper-Plugin `dev.icon.lab`.
- Loom 1.14.10 (`fabric-loom-remap`, Mojang-Mappings), läuft mit JDK 21. Neuere Loom braucht JDK 25.

## Regeln (fest)
- Offener Trainingsclient, kein Ghost-Client: keine Anti-Cheat-Umgehung, kein Silent Aim, keine Fake-Zufallsmuster, nichts verstecken oder verschleiern.
- Module mit Kampfvorteil sind `restricted`: nur Singleplayer, lokaler Server oder Freigabe durch IconLab. Prüfung an genau einer zentralen Stelle. Ohne Freigabe: aus und ausgegraut, Hinweis "Server hat Icon nicht freigegeben".
- Kein Code, keine Namen, kein Design von anderen Clients kopieren.
- Namen nie raten: gegen `genSources` prüfen. Mixins klein, kein `@Overwrite`, MixinExtras bevorzugen.
- Keine Platzhalter oder Schalter ohne Funktion. Nach jedem Modul bauen, testen, committen.
- Nie das echte Modrinth-Profil ändern.

## Befehle
- Bauen: `./gradlew build` → `mod/build/libs/icon-*.jar`, `plugin/build/libs/iconlab-*.jar`
- Quellen: `./gradlew :mod:genSources`
- Spieltest (Linux ohne Bildschirm): `xvfb-run -a ./gradlew :mod:runClientGameTest [-PcompatMods=<dir>]`

Fortschritt: `PLAN.md`. Kompatibilität: `MODS.md`.
