# Plan

Priorität laut Nutzer: wichtige PvP-Funktionen zuerst; Kompatibilität mit Standard-Mods.
Anti-Cheat des Testservers: wird in Phase 5 festgelegt.

| Phase | Inhalt | Status |
|---|---|---|
| 0 | Werkzeuge, Projekt (`mod/` + `plugin/`), Mod-Analyse | erledigt (Build grün, `MODS.md`) – wartet auf Test beim Nutzer |
| 1 | Leere Mod, Rechtsshift öffnet Fenster | erledigt (GameTest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 2 | Modulsystem, Einstellungen, Config, Freunde | offen |
| 3 | Design und Animationen | offen |
| 4 | HUD und HUD-Editor | offen |
| 5 | IconLab mit Freigabe | offen |
| 6 | Mace | offen |
| 7 | Elytra | offen |
| 8 | Totem und Inventar | offen |
| 9 | Spear | offen |
| 10 | Combat | offen |
| 11 | Crystal | offen |
| 12 | Movement, Render, Kosmetik, Hauptmenü | offen |
| 13 | IconLab-Bericht, Leistung, Aufräumen | offen |

## Phase 0/1 erledigt
- [x] Gradle-Mehrprojekt, Loom 1.14.10 + Mojang-Mappings, JDK 21
- [x] Paper-Plugin-Gerüst (Paper-API 1.21.11), Recht `iconlab.use` (Standard: OP)
- [x] Keybind-Kategorie als Objekt, einmal registriert; Rechtsshift öffnet/schließt
- [x] Client-GameTest mit Screenshots
- [x] Kompatibilitätstest mit 20 Standard-Mods
- [ ] Nutzer: `.jar` in Profilkopie getestet
