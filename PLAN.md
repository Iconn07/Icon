# Plan

Priorität laut Nutzer: wichtige PvP-Funktionen zuerst; Kompatibilität mit Standard-Mods.
Anti-Cheat des Testservers: wird in Phase 5 festgelegt.

| Phase | Inhalt | Status |
|---|---|---|
| 0 | Werkzeuge, Projekt (`mod/` + `plugin/`), Mod-Analyse | erledigt (Build grün, `MODS.md`) – wartet auf Test beim Nutzer |
| 1 | Leere Mod, Rechtsshift öffnet Fenster | erledigt (GameTest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 2 | Modulsystem, Einstellungen, Config, Freunde | erledigt (27 Unit-Tests, Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 3 | Design und Animationen | erledigt (Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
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

## Phase 3 erledigt
- [x] Eigene SDF-Pipeline: abgerundete Flächen, Verläufe, Ränder, weiche Schatten (kantenglatt bei jeder Größe)
- [x] Schrift Inter (OFL) in 5 Stilen, für jede Skalierungsstufe passend gerastert; Menügröße unabhängig von der GUI-Skalierung
- [x] Glas Voll/Reduziert/Aus (Voll nutzt die Vanilla-Unschärfe, nur einmal pro Bild, abgesichert)
- [x] Fenster verschiebbar (Position wird gespeichert, Doppelklick = Mitte), Ein-/Ausblenden 96→100 %, Seitenwechsel, Hover, Schalter, Slider, weiches Scrollen, "Weniger Bewegung"
- [x] Einstellungsfeld gleitet herein, Karten ordnen sich weich einspaltig an
- [x] Suche (Strg+F) über Module und Einstellungen; Toasts beim Umschalten
- [x] Farbwähler (Fläche, Farbton, Deckkraft, Hex)
- [x] Tab "Mods": Symbole, Einstellungen anderer Mods öffnen (über Mod Menu oder direkt über deren modmenu-Einstieg), Esc führt zurück
- [x] Tab "Einstellungen" für Icon selbst
- [x] Screenshots bei GUI-Skalierung 1–4 und 720p/1080p/1440p geprüft
- [x] 3.1 Feinschliff: flüssige Glas-Pille (Feder), Klick-Welle und Drück-Effekt, Lichtfleck unter der Maus, wanderndes Leuchten hinter dem Glas, eigene Linien-Symbole, Farbschemata (Aurora, Ozean, Sunset, Minze, Mono, Eigene), Hintergrund-Tönung, Glas-Deckkraft
- [x] Mods ohne Einstellungsseite: passende Konfig-Datei in config/ öffnen
- [ ] Nutzer: im Spiel getestet

## Bewusst verschoben
- Gemeinsame Dienste (Zielauswahl, Rotation, Inventar, Schaden) mit Prioritäten → Phase 6, beim ersten Modul, das sie nutzt
- Item-Liste im Menü → Phase 8 (InventoryCleaner/Refill)
- Echte Lichtbrechung im Glas ist technisch nicht möglich (Shader kann den Bildschirm beim Zeichnen nicht lesen); nachgebildet mit Lichtkante
- Einstellungen anderer Mods gehen nur, wenn die Mod sie für Mod Menu anbietet und Mod Menu installiert ist
