# Kompatibilität mit Standard-Mods (Minecraft 1.21.11, Fabric)

Grundlage: die verbreitetsten Client-Mods, direkt von Modrinth geladen (Stand 21.12.2026).
Aus jeder `.jar` wurden `fabric.mod.json` und die Mixin-Configs gelesen; die Mixin-Ziele sind in
Mojang-Namen übersetzt. Danach lief der Client-GameTest von Icon mit allen Mods zusammen
(104 Mods inkl. Fabric-API-Teilmodule): Start, Welt, Menü öffnen/schließen ohne Fehler.

> Dein eigenes Profil ist hier noch nicht erfasst. Kommen Mods dazu, wird diese Liste ergänzt.

## Mods

| Mod | Version | `breaks` / `conflicts` (relevant) | Berührt |
|---|---|---|---|
| Sodium | 0.8.15 | Fabric API < 0.140, Iris ≤ 1.10.7 | Rendering (Level, Entity, Items, Fog), GuiGraphics, Debug-Overlay |
| Iris | 1.10.8 | Sodium-Abhängig | Rendering fast komplett, LightTexture, Hand, Partikel, Gui, Titelbild |
| Lithium | 0.21.4 | – | Logik (ItemStack), kein Rendering |
| Sodium Extra | 0.9.6 | – | Fog, Sky, Partikel, Camera, Gui |
| Reese's Sodium Options | 2.2.9 | – | nur Optionsmenü |
| ImmediatelyFast | 1.14.4 | – | GuiGraphics, GuiRenderState, Font, RenderBuffers |
| EntityCulling | 1.12.3 | – | LevelRenderer, EntityRenderer, LivingEntityRenderer |
| FerriteCore | 8.2.0 | – | nur Speicher |
| Dynamic FPS | 3.11.6 | conflicts: smoothmenu | GameRenderer, Gui, Options |
| Mod Menu | 17.1.0-beta.2 | – | Titelbild, Pausemenü |
| Zoomify | 2.15.2 | – | GameRenderer (FOV), MouseHandler, Gui |
| AppleSkin | 3.0.8 | – | Gui (Hunger), Tooltips |
| BetterF3 | 17.0.0 | – | Debug-Overlay, Gui, KeyboardHandler |
| Continuity | 3.0.1-beta.1 | Sodium < 0.8.2 | Block-Texturen |
| 3D Skin Layers | 1.12.0 | – | Spieler-Renderer, Köpfe |
| Not Enough Animations | 1.12.8 | – | ItemInHandRenderer, LivingEntityRenderer |
| Krypton | 0.2.10 | – | Netzwerk |
| Cloth Config, YACL, Fabric Language Kotlin | – | – | Bibliotheken |

## Mögliche Konflikte und wie Icon damit umgeht

| Bereich | Mod | Icon-Modul | Umgang |
|---|---|---|---|
| Kamera | Zoomify | Zoom | Icon-Zoom standardmäßig **aus**, Hinweis „Zoomify ist installiert“. |
| Kamera | – | Freelook | Kein Standard-Mod greift in `Camera` ein außer Sodium Extra (nur Fog). Eigener Mixin klein halten. |
| Rendering | Not Enough Animations | 1.7-Animationen | Standardmäßig **aus**, beide verändern die Hand. |
| Rendering | Iris | Fullbright | Nicht über `LightTexture` (Iris hängt dort), sondern über einen Gamma-Wert. |
| Rendering | EntityCulling | ESP, Nametags, Tracers | ESP liest Spieler aus der Welt, nicht aus dem Renderer, damit verdeckte Spieler trotzdem erscheinen. Zeichnen über die Fabric World Render Events. |
| Rendering | Iris (Shader) | ESP, HoleESP, Trajectories | Mit Shaderpack in Phase 12 gesondert testen. |
| Rendering | 3D Skin Layers | Capes, ChinaHat | Eigene Render-Layer, keine Mixins in `AvatarRenderer`. |
| HUD | ImmediatelyFast | Menü, HUD | Nur `GuiGraphics` und eigene `RenderPipeline`s, kein direktes GL. Wird bei jedem Design-Schritt mitgetestet. |
| HUD | BetterF3, Sodium | FPS/Koordinaten | Keine Überschneidung (Debug-Overlay vs. eigenes HUD). |
| HUD | AppleSkin | Rüstung/Effekte | Positionen kollidieren nicht mit dem Hunger-Balken; HUD-Editor erlaubt Verschieben. |
| Eingabe | Zoomify, BetterF3 | Tasten | Rechtsshift ist frei. Icon belegt außer dem Menü standardmäßig keine Tasten. |
| Inventar | Lithium | Totem/Inventar | Lithium ändert nur interne Logik, Icon nutzt Vanilla-Klick-Pakete. |
| Hauptmenü | Mod Menu, Iris | Eigenes Hauptmenü | Eigenes Menü behält den „Mods“-Knopf; abschaltbar. |

## Kompatibilitätstest wiederholen

```
./gradlew :mod:runClientGameTest -PcompatMods=<Ordner mit den Mod-Jars>
```
