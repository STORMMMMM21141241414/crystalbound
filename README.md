# Crystalbound (Arbeitstitel)

Fabric-Mod für Minecraft Java 26.1.2 nach dem Dokument „Entwicklungsfaden: Minecraft-Mod mit eigenen Pals“.
Im Spiel ist alles auf Englisch, die Kreaturen heißen dort „Companions“.

## Mit dem Prism Launcher testen

1. Im Prism Launcher **Instanz hinzufügen**, Version **26.1.2**, Mod-Loader **Fabric**.
2. Instanz **bearbeiten › Mods › Mods herunterladen**: **Fabric API** installieren.
3. Unter **Mods › Datei hinzufügen** die Datei `crystalbound-0.8.1.jar` auswählen.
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
/locate biome crystalbound:ash_basin
/locate structure crystalbound:ash_basin_arena
/locate structure crystalbound:elder_grove_arena
/locate structure crystalbound:storm_reef_arena
/give @s crystalbound:sun_sigil
/give @s crystalbound:storm_sigil
/summon crystalbound:solareth
/crystalbound dragon nova
```

Weitere Befehle: `/crystalbound reset` (Fortschritt löschen), `/crystalbound resetstats` (Statpunkte zurück).
`/crystalbound dragon <Angriff>` lässt den nächsten Drachen genau diesen Angriff ausführen und danach warten, `/crystalbound dragon fight` lässt ihn wieder von selbst kämpfen.

## Was schon geht

- **63 Companions:** In jedem Biom leben vier oder fünf Arten, auch in Meeren, Höhlen, im Nether und im End (Liste unten). Verwandte Biome teilen sich Arten. Sie spawnen von selbst, wehren sich und fliehen bei wenig Leben.
- **Fangen:** Kristall werfen (Rechtsklick). Die Chance steigt, je weniger Leben das Ziel hat. Der Eisenkristall gibt +15 Prozentpunkte, Köder +10 für 30 Sekunden. Die Netzfalle hält kleine Companions 5 Sekunden fest.
- **Team:** Drei Plätze, links im Bild. Ist das Team voll, bleibt der Fang im Kristall. Besiegte Companions erholen sich im Team.
- **Kampf:** Der Companion folgt dir, greift dein Ziel an und nutzt zwei Fähigkeiten. Ein starkes Element macht 1,5-fachen Schaden. Rechtsklick mit leerer Hand lässt ihn sitzen.
- **Spieler-Level:** Erfahrung fürs Sammeln, Kämpfen und Fangen, 2 Rezeptpunkte und 2 Statpunkte pro Level. Die lila Leiste über den Inventarplätzen ersetzt die normale Erfahrungsleiste. Minecrafts eigene Level gibt es weiter, sie erscheinen beim Verzaubern und am Amboss.
- **Rezeptbaum:** Alle Minecraft-Rezepte sind anfangs gesperrt, auch in Ofen, Steinsäge, Schmiedetisch und Crafter. Öfen und Crafter merken sich, was ihre Benutzer freigeschaltet haben. Nach dem Kauf eines Pakets also einmal öffnen.
- **Zwei Drachen:** Solareth und Noctyrr, Bosse auf Level 50 mit eigenen Arenen (siehe unten).
- **Gefahrenlevel:** Gegner sind je nach Biom stärker, nachts und in Höhlen zusätzlich.

## Seltene Biome und Boss-Arenen

Elf seltene Biome mit eigenem Himmel, Nebel, Boden und riesigen Landmarken. Jedes ist 400 bis 750 Blöcke breit, und in der Mitte steht immer seine Arena.
Pro 2048 × 2048 Blöcke gibt es höchstens eines, nie direkt am Weltursprung. In bestehenden Welten erscheinen sie nur in neu erzeugten Gebieten.

| Biom | Gefahr | Aussehen |
|---|---|---|
| Ash Basin | 25 | graue Asche, verkohlte Bäume, Lavaspalten |
| Mist Marsh | 15 | dichter Nebel, leuchtendes Schilf, Ruinen |
| Echo Canyon | 32 | rote Felsbögen und Felsnadeln |
| Elder Grove | 50 | Wald mit Baumriesen und Glühwürmchen |
| Void Rift | 50 | violetter Himmel, Endstein, Obsidianstacheln |
| Crystal Forest | 28 | Amethystspitzen, rosa Bäume |
| Glacier Crown | 35 | riesige Eisspitzen und Eisbögen |
| Glowshroom Hollow | 30 | leuchtende Riesenpilze |
| Titan Boneyard | 38 | Wüste voller Riesenskelette |
| Sunken Kingdom | 32 | versunkene Tempel im Meer |
| Storm Reef | 50 | dunkles Meer mit Felsnadeln |

**Die Arenen** sind rund 150 Blöcke breit. Die Kampffläche ist eben, misst 93 Blöcke und ist nach oben offen. Acht Säulen bieten Deckung.
Darum liegen ein Graben mit vier Brücken, Tribünen und eine Mauer mit vier Toren. Normale Monster spawnen dort nicht.
In der Mitte steht ein Altar. In Elder Grove und Storm Reef lässt sich dort ein Drache beschwören, die übrigen Bosse fehlen noch.

## Die beiden Drachen

Wo ein Angriff einschlägt, zeigen Ringe und Bahnen aus Ender-Partikeln am Boden: gold-orange bei Solareth, blitzgelb bei Noctyrr. Eine zweite Linie läuft auf den Rand zu. Kommt sie an, schlägt es ein.

1. Auf Level 45 das Rezeptpaket **Dragon Sigils** kaufen (4 Punkte).
2. **Sun Sigil** herstellen (4 Goldbarren, 2 Lohenstaub, 2 Diamanten, 1 Eisenkristall) oder **Storm Sigil** (4 Kupferbarren, 2 Prismarinscherben, 2 Diamanten, 1 Eisenkristall).
3. Damit den Altarblock in der Mitte der Arena rechtsklicken: das Sun Sigil in **Elder Grove** ruft **Solareth**, das Storm Sigil in **Storm Reef** ruft **Noctyrr**.

- Beide haben 1000 Leben. Jeder weitere Spieler verringert den Schaden, den sie nehmen, so als hätten sie 50 % mehr Leben.
- Leuchtende Flächen am Boden zeigen, wo gleich etwas einschlägt. Nach jedem Angriff folgt eine kurze Pause zum Zuschlagen.
- Bei halbem Leben brüllen sie und werden schneller. Danach und noch einmal bei einem Viertel kommt der große Angriff.
- Jeder leuchtende Ring, der über den Boden nach außen läuft, macht Schaden. Mit einem Sprung im richtigen Moment kommt man darüber, auch in einem Krater.
- Betäubt nehmen sie 1,5-fachen Schaden.
- Der Sieg gibt allen Beteiligten 1000 Erfahrung, dazu Diamanten, Eisenkristalle, Netherit und mehr.
- Sind 10 Sekunden lang alle Spieler tot oder fort, verschwindet der Drache und das Sigil liegt wieder auf dem Altar.
- **Die Arena geht zu Bruch:** Einschläge reißen Krater, Feuer und Blitze verbrennen den Boden, die Nova kappt die Säulen, und Noctyrrs Sturmlauf bricht eine Säule zu einem Stumpf. Kurze Säulen schützen weiter, brauchen aber mehr Vorsicht. Der Schaden bleibt nach dem Kampf und nach einem Neustart. Erst bei der nächsten Beschwörung setzt sich die Arena wieder zusammen.
- Der Altar und alles außerhalb der Arena bleiben heil. Mit `/gamerule minecraft:mob_griefing false` bleibt auch der Boden ganz.
- Brüllen, Schritte, Warnungen und Einschläge haben eigene Klänge mit Untertiteln.

| Solareth | So weicht man aus |
|---|---|
| Biss | zur Seite oder nach hinten gehen und über die kleine Welle springen |
| Feueratem, schwenkt von einer Seite zur anderen | dicht unter das Kinn laufen oder hinter eine Säule |
| Drei Salven aus Federn | hinter eine Säule oder durch die Lücken |
| Schwanzschlag im Kreis | mindestens 11 Blöcke Abstand |
| Lichtsäulen fallen aus kleinen Sonnen am Himmel und bleiben stehen. Danach verbinden Strahlen sie zu einem Sternbild, und in seine Mitte fällt eine riesige Säule | in Bewegung bleiben, die Säulen nicht berühren, von den Linien weg und am Ende aus der Mitte heraus |
| Sturzflug mit Explosionen, wütend dreimal | quer zur markierten Bahn laufen, bei der Landung über die Welle springen |
| **Nova** über dem Altar | hinter eine Säule, danach ist er betäubt |

| Noctyrr | So weicht man aus |
|---|---|
| Zwei Krallenhiebe und ein Schlag mit beiden | hinter ihn laufen, bei jedem Schlag über die Welle springen |
| Sprung auf eine markierte Stelle | weglaufen und über die Welle springen |
| Sturmlauf | vor eine Säule stellen und ausweichen: rennt er dagegen, ist er betäubt |
| Blitze in Strahlen, versetzten Strahlen und Kreisen | in die Lücken gehen, nach jedem Schlag wechseln |
| Drei Blitzlanzen | im letzten Moment zur Seite |
| Schwanzschlag im Kreis | mindestens 12 Blöcke Abstand |
| **Overload** auf dem Altar, fünf Schläge in einem Gewittersturm mit 300 Blitzen | den kleinen Kreisen am Boden ausweichen und abwechselnd dicht bei ihm und weit weg stehen, zuerst dicht bei ihm, danach ist er betäubt |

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
| Ash Basin | Embernewt, Cindermane, Ashwing, Basalting, Cinderpuff |
| Mist Marsh | Mudgulp, Bogcroc, Lilyturtle, Gloomcap, Soulisk |
| Echo Canyon | Rockhorn, Echokit, Dunecoil, Galehawk, Zebrolt |
| Elder Grove | Mossbuck, Bramblebear, Fernadon, Thornhog, Blossomoth |
| Void Rift | Voidray, Enderpup, Chorusprite, Starwisp, Shulkite |
| Crystal Forest | Pebblit, Gembat, Starwisp, Petalhare, Shadefox |
| Glacier Crown | Glacierhorn, Frostfang, Auroralynx, Snowpuff |
| Glowshroom Hollow | Sporesnail, Glowgeck, Lumisnail, Warpfawn, Gloomcap |
| Titan Boneyard | Rockhorn, Dunescuttle, Mirajackal, Soulisk, Wardling |
| Sunken Kingdom | Mantide, Coralclaw, Jellume, Lilyturtle, Abyssangler |
| Storm Reef | Zapeel, Narwhisp, Jellume, Gillfin, Abyssangler |

## Abweichungen vom Dokument

- **Modelle:** Die Companions sind Quader-Modelle aus `tools/pal_models.py`, nicht aus Blender. BlendLib ist noch nicht eingebaut. Die Verbindung steckt nur in `PalRenderers`, dort lassen sich Blender-Modelle später einsetzen.
- **Zusätzliche Pakete:** „Everyday Crafting“ (Level 5) enthält alle übrigen Minecraft-Rezepte. Truhe und Bett sind vom Fangkristall getrennt.
- **Elemente:** Als Kreis angelegt: Feuer > Pflanze > Erde > Blitz > Wasser > Feuer.
- **Ein Companion gleichzeitig:** Drei im Team (im Entwicklungsfaden fünf), aber immer nur einer in der Welt.

- **Neue Biome:** Eigene Weltgenerierung statt der Bibliothek Biolith, damit die Arena immer genau in der Biommitte liegt. Der Kristallwald steht schon in der Oberwelt.

## Noch offen

Arbeit in der Basis (E), Kristallschleuder und Schlafpfeil (D), Lexikon, Reiten, Zucht und eigene Mobs (F), Dörfer und Strukturen (G),
Die Bosse für die übrigen neun Arenen (H), Wegpunkte und Dungeons (I), und die Splitterlande (L).

## Werte ändern

Alles liegt als JSON unter `src/main/resources/data/crystalbound/`: `pal_species`, `recipe_packs`, `biome_danger` und `recipe`.

Die Dateien der Companions erzeugt `tools/pals.py`. Dort stehen Werte, Fähigkeiten und Biome aller Arten an einer Stelle, die Modelle in `tools/pal_models.py`.
Farben, Pflanzen und Landmarken der seltenen Biome stehen in `tools/biomes.py`, Boden und Arenen in `RareBiome.java`.
Die Klänge der Drachen berechnet `tools/make_sounds.py` (braucht numpy und ffmpeg), samt `sounds.json`, Untertiteln und `ModSounds.java`.
Nach einer Änderung das Skript laufen lassen und neu bauen. Direkt geänderte Dateien überschreibt es.

## Bauen

Braucht Java 25.

```
./gradlew build                # fertige Datei: build/libs/crystalbound-0.8.1.jar
./gradlew test                 # Formeln und Daten
./gradlew runClientGameTest    # spielt die Kernpunkte in einem echten Client durch
python3 tools/make_textures.py # Texturen neu zeichnen
python3 tools/biomes.py        # Dateien der seltenen Biome und Arenen neu erzeugen
python3 tools/make_sounds.py   # Klänge der Drachen neu berechnen
python3 tools/pals.py         # alle Dateien der Companions neu erzeugen
```
