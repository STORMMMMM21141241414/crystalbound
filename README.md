# Crystalbound (Arbeitstitel)

Fabric-Mod für Minecraft Java 26.1.2 nach dem Dokument „Entwicklungsfaden: Minecraft-Mod mit eigenen Pals“.
Im Spiel ist alles auf Englisch, die Kreaturen heißen dort „Companions“.

## Mit dem Prism Launcher testen

1. Im Prism Launcher **Instanz hinzufügen**, Version **26.1.2**, Mod-Loader **Fabric**.
2. Instanz **bearbeiten › Mods › Mods herunterladen**: **Fabric API** installieren.
3. Unter **Mods › Datei hinzufügen** die Datei `crystalbound-0.4.1.jar` auswählen.
4. Unter **Einstellungen › Java** muss **Java 25** eingestellt sein. Prism kann es selbst herunterladen.
5. Instanz starten und eine **neue Welt** anlegen, zum schnellen Ausprobieren mit erlaubten Cheats.

## Tasten

| Taste | Wirkung |
|---|---|
| R | Companion rufen oder zurückholen |
| V | Nächsten Companion auswählen |
| K | Menü: Rezepte, Statpunkte, Team |

Das Menü öffnet sich auch über den Kristall-Knopf im Inventar, neben dem Rezeptbuch (im Kreativmodus links neben dem Fenster).
Es sieht aus wie ein aufgeschlagenes Buch mit drei Kapiteln. Geblättert wird mit den Lesezeichen oder den Pfeilen unten.
Ein goldener Punkt am Knopf zeigt freie Punkte an. **E** oder **Esc** führt zurück ins Inventar.

Die Tasten lassen sich in den Steuerungs-Einstellungen unter „Crystalbound“ ändern.

## Schnelltest mit Cheats

```
/crystalbound xp 500
/give @s crystalbound:catch_crystal 16
/summon crystalbound:embernewt
/locate biome minecraft:savanna
```

Weitere Befehle: `/crystalbound reset` (Fortschritt löschen), `/crystalbound resetstats` (Statpunkte zurück).

## Was schon geht

- **63 Companions:** In jedem Biom leben vier oder fünf Arten, auch in Meeren, Höhlen, im Nether und im End (Liste unten). Verwandte Biome teilen sich Arten. Sie spawnen von selbst, wehren sich und fliehen bei wenig Leben.
- **Fangen:** Kristall werfen (Rechtsklick). Die Chance steigt, je weniger Leben das Ziel hat. Der Eisenkristall gibt +15 Prozentpunkte, Köder +10 für 30 Sekunden. Die Netzfalle hält kleine Companions 5 Sekunden fest.
- **Team:** Drei Plätze, links im Bild. Ist das Team voll, bleibt der Fang im Kristall. Besiegte Companions erholen sich im Team.
- **Kampf:** Der Companion folgt dir, greift dein Ziel an und nutzt zwei Fähigkeiten. Ein starkes Element macht 1,5-fachen Schaden. Rechtsklick mit leerer Hand lässt ihn sitzen.
- **Spieler-Level:** Erfahrung fürs Sammeln, Kämpfen und Fangen, 2 Rezeptpunkte und 2 Statpunkte pro Level. Die lila Leiste über den Inventarplätzen ersetzt die normale Erfahrungsleiste. Minecrafts eigene Level gibt es weiter, sie erscheinen beim Verzaubern und am Amboss.
- **Rezeptbaum:** Alle Minecraft-Rezepte sind anfangs gesperrt, auch in Ofen, Steinsäge, Schmiedetisch und Crafter. Öfen und Crafter merken sich, was ihre Benutzer freigeschaltet haben. Nach dem Kauf eines Pakets also einmal öffnen.
- **Gefahrenlevel:** Gegner sind je nach Biom stärker, nachts und in Höhlen zusätzlich.

## Welche Companions wo leben

| Biom | Arten |
|---|---|
| Plains, Sunflower Plains | Sparkweasel, Puffram, Burrowl, Petalhare, Voltbee |
| Meadow, Cherry Grove | Puffram, Petalhare, Blossomoth, Voltbee |
| Flower Forest | Mossbuck, Petalhare, Blossomoth, Voltbee, Nutterling |
| Forest, Birch Forest, Old Growth Birch Forest | Mossbuck, Nutterling, Burrowl, Blossomoth, Thornhog |
| Dark Forest, Pale Garden | Mossbuck, Gloomcap, Shadefox, Thornhog, Burrowl |
| Taiga, Old Growth Pine Taiga, Old Growth Spruce Taiga, Windswept Forest | Mossbuck, Shadefox, Thornhog, Nutterling, Bramblebear |
| Snowy Plains, Ice Spikes, Snowy Taiga, Grove | Frostfang, Snowpuff, Glacierhorn, Auroralynx |
| Swamp, Mangrove Swamp | Mudgulp, Bogcroc, Gloomcap, Lilyturtle, Voltbee |
| Desert | Embernewt, Dunescuttle, Cactling, Dunecoil, Mirajackal |
| Badlands, Eroded Badlands, Wooded Badlands | Embernewt, Dunescuttle, Dunecoil, Mirajackal, Rockhorn |
| Savanna, Savanna Plateau, Windswept Savanna | Embernewt, Zebrolt, Rockhorn, Cindermane, Mirajackal |
| Jungle, Sparse Jungle | Vinemonk, Stormacaw, Fernadon, Mudgulp |
| Bamboo Jungle | Vinemonk, Stormacaw, Fernadon, Mudgulp, Bramblebear |
| Windswept Hills, Windswept Gravelly Hills, Stony Peaks | Sparkweasel, Cragoat, Galehawk, Pebblit |
| Snowy Slopes, Frozen Peaks, Jagged Peaks | Cragoat, Galehawk, Frostfang, Auroralynx |
| Beach, Stony Shore | Coralclaw, Tidegull, Lilyturtle, Pebblit |
| Snowy Beach | Snowpuff, Tidegull, Coralclaw, Frostfang |
| River | Ripplotter, Gillfin, Lilyturtle, Zapeel |
| Frozen River | Snowpuff, Ripplotter, Gillfin, Narwhisp |
| Warm Ocean, Lukewarm Ocean | Gillfin, Zapeel, Jellume, Coralclaw, Mantide |
| Ocean, Cold Ocean | Gillfin, Zapeel, Jellume, Mantide, Kelpling |
| Deep Lukewarm Ocean, Deep Ocean, Deep Cold Ocean | Zapeel, Jellume, Mantide, Kelpling, Abyssangler |
| Frozen Ocean | Narwhisp, Jellume, Mantide, Gillfin, Snowpuff |
| Deep Frozen Ocean | Narwhisp, Jellume, Mantide, Gillfin, Abyssangler |
| Mushroom Fields | Gloomcap, Mudgulp, Sporesnail, Pebblit, Blossomoth |
| Lush Caves | Glowgeck, Gembat, Lumisnail, Drillmole |
| Dripstone Caves | Gembat, Drillmole, Dripstalker, Lumisnail |
| Deep Dark | Echokit, Wardling, Gembat, Dripstalker |
| Nether Wastes, Basalt Deltas | Magmaw, Ashwing, Basalting, Cinderpuff |
| Crimson Forest | Crimsprout, Magmaw, Ashwing, Cinderpuff |
| Warped Forest | Warpfawn, Soulisk, Ashwing, Cinderpuff |
| Soul Sand Valley | Soulisk, Ashwing, Basalting, Cinderpuff |
| The End, End Highlands, End Midlands, End Barrens, Small End Islands | Voidray, Enderpup, Chorusprite, Starwisp, Shulkite |

## Abweichungen vom Dokument

- **Modelle:** Die Companions sind Quader-Modelle aus `tools/pal_models.py`, nicht aus Blender. BlendLib ist noch nicht eingebaut. Die Verbindung steckt nur in `PalRenderers`, dort lassen sich Blender-Modelle später einsetzen.
- **Zusätzliche Pakete:** „Everyday Crafting“ (Level 5) enthält alle übrigen Minecraft-Rezepte. Truhe und Bett sind vom Fangkristall getrennt.
- **Elemente:** Als Kreis angelegt: Feuer > Pflanze > Erde > Blitz > Wasser > Feuer.
- **Ein Companion gleichzeitig:** Drei im Team (im Entwicklungsfaden fünf), aber immer nur einer in der Welt.

## Noch offen

Arbeit in der Basis (E), Kristallschleuder und Schlafpfeil (D), Lexikon, Reiten, Zucht und eigene Mobs (F), Dörfer und Strukturen (G),
Bosse (H), Wegpunkte und Dungeons (I), neue Biome (K) und die Splitterlande (L).

## Werte ändern

Alles liegt als JSON unter `src/main/resources/data/crystalbound/`: `pal_species`, `recipe_packs`, `biome_danger` und `recipe`.

Die Dateien der Companions erzeugt `tools/pals.py`. Dort stehen Werte, Fähigkeiten und Biome aller Arten an einer Stelle, die Modelle in `tools/pal_models.py`.
Nach einer Änderung das Skript laufen lassen und neu bauen. Direkt geänderte Dateien überschreibt es.

## Bauen

Braucht Java 25.

```
./gradlew build                # fertige Datei: build/libs/crystalbound-0.4.1.jar
./gradlew test                 # Formeln und Daten
./gradlew runClientGameTest    # spielt die Kernpunkte in einem echten Client durch
python3 tools/make_textures.py # Texturen neu zeichnen
python3 tools/pals.py         # alle Dateien der Companions neu erzeugen
```
