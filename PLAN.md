# Plan

Priorität laut Nutzer: wichtige PvP-Funktionen zuerst; Kompatibilität mit Standard-Mods.
Anti-Cheat des Testservers: wird in Phase 5 festgelegt.

| Phase | Inhalt | Status |
|---|---|---|
| 0 | Werkzeuge, Projekt (`mod/` + `plugin/`), Mod-Analyse | erledigt (Build grün, `MODS.md`) – wartet auf Test beim Nutzer |
| 1 | Leere Mod, Rechtsshift öffnet Fenster | erledigt (GameTest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 2 | Modulsystem, Einstellungen, Config, Freunde | erledigt (27 Unit-Tests, Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 3 | Design und Animationen (3.2: Startseite, Statistik, aufklappende Module) | erledigt (30 Unit-Tests, Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 4 | HUD und HUD-Editor (11 Anzeigen, Editor mit Einrasten) | erledigt (41 Unit-Tests, Spieltest grün, auch mit 20 Standard-Mods) – wartet auf Test beim Nutzer |
| 5 | IconLab mit Freigabe | offen |
| 6 | Mace | offen |
| 7 | Elytra | offen |
| 8 | Totem und Inventar | offen |
| 9 | Spear | offen |
| 10 | Combat | offen |
| 11 | Crystal | offen |
| 12 | Movement, Render, Effekte und Kosmetik (siehe unten), Hauptmenü | offen |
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
- [x] 3.1 Feinschliff: flüssige Glas-Pille (Feder), Klick-Welle und Drück-Effekt, Lichtfleck unter der Maus, wanderndes Leuchten hinter dem Glas, eigene Linien-Symbole, Farbschemata, Hintergrund-Tönung, Glas-Deckkraft
- [x] Mods ohne Einstellungsseite: passende Konfig-Datei in config/ öffnen
- [x] 3.2 nach dem Video des Nutzers (ohne den schweren Wolken-/Himmelseffekt am Ende):
  - ruhiger dunkler Look, dezente Kanten, Akzent sparsam; Akzentfarbe als Farbpunkte (9 Farben + Eigene)
  - Startseite: Begrüßung, Spielerkarte (Kopf, Online-Puls, Sitzung/Heute/Tage in Folge, FPS-Kurve), Modul-Ring mit Kategorien, aktive Module zum Schalten, Konfig, Freunde, Tasten
  - Statistik-Seite: eigener Skin in 3D (drehbar), Heute/Gesamt/Sitzungen, Spielzeit 7 Tage, Aktivität 12 Wochen, meistgenutzte Module (nur lokal in `config/icon/stats.json`)
  - Module als Zeilen, Einstellungen klappen in der Karte auf (Feder), Esc klappt zu
  - Einstellungen in Abschnitten: Darstellung, Animation, Klang, Steuerung (öffnet Minecrafts Tastenbelegung)
  - Größe Klein/Normal/Groß/Sehr groß, UI-Klänge mit Lautstärke, Auswahl mit Pfeilen bei vielen Optionen
  - Animationen: Karten erscheinen gestaffelt, Zahlen zählen hoch, Ring und Balken füllen sich, Kurve baut sich auf, Hover hebt an, Tooltip mit Verzögerung
- [ ] Nutzer: im Spiel getestet

## Phase 4 erledigt
- [x] HUD-Elemente sind freie Module (Kategorie HUD) mit Größe, Hintergrund, Taste; Position pro Profil gespeichert
- [x] Position: Anker an Ecke/Kante/Mitte + Abstand, Größe folgt der GUI-Skalierung, bleibt immer auf dem Bildschirm
- [x] HUD-Editor: ziehen, Einrasten an Rand/Mitte/anderen Elementen mit Hilfslinien, Shift = frei, Mausrad = Größe, Rechtsklick = Einstellungen, R = zurücksetzen, Liste zum An/Aus
- [x] Einstieg: Startseite (HUD-Karte), Kategorie HUD (Leiste oben), eigene Taste (frei belegbar)
- [x] Anzeigen: Modulliste, FPS, Ping, CPS, Koordinaten (Richtung, Nether), Tastenanzeige, Rüstung, Effekte (ersetzt Vanilla), Angriffs-Cooldown, Ziel-Anzeige, Zähler (Totem, Perle, Windkugel)
- [x] F1 blendet aus, F3 hat Vorrang; Panik-Taste lässt Anzeigen an
- [x] Toasts neu: Pillen oben in der Mitte

## Ideen aus den Videos (geplant, Umsetzung in den Phasen)
Alles offen sichtbar, nichts davon verschafft einen Kampfvorteil; schwere Effekte schalten sich aus, wenn Iris-Shader aktiv sind.
- Phase 12 Effekte: Sprungkreise, Treffer- und Kill-Effekte (Partikel, Schockwelle), Leuchten um Spieler, Bloom, Handleuchten, Schwebepartikel
- Phase 12 Kosmetik: eigene Schwert-/Messer-Modelle (eigene Grafiken), Flügel, Umhang
- Bewusst nicht: schwerer Wolken-/Himmelseffekt (vom Nutzer abgewählt)

## Bewusst verschoben
- Gemeinsame Dienste (Zielauswahl, Rotation, Inventar, Schaden) mit Prioritäten → Phase 6, beim ersten Modul, das sie nutzt
- Item-Liste im Menü → Phase 8 (InventoryCleaner/Refill)
- Echte Lichtbrechung im Glas ist technisch nicht möglich (Shader kann den Bildschirm beim Zeichnen nicht lesen); nachgebildet mit Lichtkante
- Einstellungen anderer Mods gehen nur, wenn die Mod sie für Mod Menu anbietet und Mod Menu installiert ist
