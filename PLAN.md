# Plan

Priorität laut Nutzer: wichtige PvP-Funktionen zuerst; Kompatibilität mit Standard-Mods.
Anti-Cheat des Testservers: wird in Phase 5 festgelegt.

| Phase | Inhalt | Status |
|---|---|---|
| 0 | Werkzeuge, Projekt (`mod/` + `plugin/`), Mod-Analyse | erledigt (Build grün, `MODS.md`) – wartet auf Test beim Nutzer |
| 1 | Leere Mod, Rechtsshift öffnet Fenster | erledigt (GameTest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 2 | Modulsystem, Einstellungen, Config, Freunde | erledigt (27 Unit-Tests, Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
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

## Phase 2 erledigt
- [x] Einstellungen: Schalter, Slider, Bereich, Auswahl, Farbe, Taste, Item-Liste (Standardwert, Tooltip, Zurücksetzen)
- [x] Module: `restricted`, Taste (Umschalten/Halten), Wunsch (`enabled`) getrennt vom Laufen (`running`)
- [x] Zentrale Freigabe `core/Access`: Singleplayer, Server auf diesem PC, IconLab-Freigabe (wird in Phase 5 befüllt)
- [x] Config: Profile als JSON, Autosave nach 1 s, Import/Export, Profilwechsel per Taste, kaputte Datei → Sicherung + Standardwerte
- [x] Freunde: Liste im Menü, Mittelklick auf Spieler, Hinzufügen per Name
- [x] Taste "Alles aus" (Standard: Ende)
- [x] Module: Sprint, Fullbright (Gamma, Iris-verträglich), Zoom (aus, wenn Zoomify installiert)
- [x] Menü funktional: Kategorien, Karten (Links/Rechts/Mittelklick), Einstellungsspalte, Profile, Freunde
- [ ] Nutzer: im Spiel getestet

## Bewusst verschoben
- Gemeinsame Dienste (Zielauswahl, Rotation, Inventar, Schaden) mit Prioritäten → Phase 6, beim ersten Modul, das sie nutzt
- Farb-Auswahl im Menü → Phase 3 (Akzentfarbe); Item-Liste im Menü → Phase 8 (InventoryCleaner/Refill)
- Suche (Strg+F), Toasts, Glas-Design, Animationen, Skalierung ohne Unschärfe → Phase 3
- Tab "Mods" → Phase 3
