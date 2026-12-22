# Crystalbound (Arbeitstitel)

Fabric-Mod für Minecraft Java 26.1.2 nach dem Dokument „Entwicklungsfaden: Minecraft-Mod mit eigenen Pals“.
Im Spiel ist alles auf Englisch, die Kreaturen heißen dort „Companions“.

## Mit dem Prism Launcher testen

1. Im Prism Launcher **Instanz hinzufügen**, Version **26.1.2**, Mod-Loader **Fabric**.
2. Instanz **bearbeiten › Mods › Mods herunterladen**: **Fabric API** installieren.
3. Unter **Mods › Datei hinzufügen** die Datei `crystalbound-0.3.0.jar` auswählen.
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

- **Drei Companions:** Embernewt (Wüste, Savanne), Mossbuck (Wald, Taiga), Sparkweasel (Ebene, Berge). Sie spawnen von selbst, wehren sich und fliehen bei wenig Leben.
- **Fangen:** Kristall werfen (Rechtsklick). Die Chance steigt, je weniger Leben das Ziel hat. Der Eisenkristall gibt +15 Prozentpunkte, Köder +10 für 30 Sekunden. Die Netzfalle hält kleine Companions 5 Sekunden fest.
- **Team:** Drei Plätze, links im Bild. Ist das Team voll, bleibt der Fang im Kristall. Besiegte Companions erholen sich im Team.
- **Kampf:** Der Companion folgt dir, greift dein Ziel an und nutzt zwei Fähigkeiten. Ein starkes Element macht 1,5-fachen Schaden. Rechtsklick mit leerer Hand lässt ihn sitzen.
- **Spieler-Level:** Erfahrung fürs Sammeln, Kämpfen und Fangen, 2 Rezeptpunkte und 2 Statpunkte pro Level.
- **Rezeptbaum:** Alle Minecraft-Rezepte sind anfangs gesperrt, auch in Ofen, Steinsäge, Schmiedetisch und Crafter. Öfen und Crafter merken sich, was ihre Benutzer freigeschaltet haben. Nach dem Kauf eines Pakets also einmal öffnen.
- **Gefahrenlevel:** Gegner sind je nach Biom stärker, nachts und in Höhlen zusätzlich.

## Abweichungen vom Dokument

- **Modelle:** Die Companions sind Quader-Modelle im Code, nicht aus Blender. BlendLib ist noch nicht eingebaut. Die Verbindung steckt nur in `PalRenderers`, dort lassen sich Blender-Modelle später einsetzen.
- **Zusätzliche Pakete:** „Everyday Crafting“ (Level 5) enthält alle übrigen Minecraft-Rezepte. Truhe und Bett sind vom Fangkristall getrennt.
- **Elemente:** Als Kreis angelegt: Feuer > Pflanze > Erde > Blitz > Wasser > Feuer.
- **Ein Companion gleichzeitig:** Drei im Team (im Entwicklungsfaden fünf), aber immer nur einer in der Welt.

## Noch offen

Arbeit in der Basis (E), Kristallschleuder und Schlafpfeil (D), Lexikon, Reiten, Zucht und eigene Mobs (F), Dörfer und Strukturen (G),
Bosse (H), Wegpunkte und Dungeons (I), neue Biome (K) und die Splitterlande (L).

## Werte ändern

Alles liegt als JSON unter `src/main/resources/data/crystalbound/`: `pal_species`, `recipe_packs`, `biome_danger` und `recipe`.

## Bauen

Braucht Java 25.

```
./gradlew build                # fertige Datei: build/libs/crystalbound-0.3.0.jar
./gradlew test                 # Formeln und Daten
./gradlew runClientGameTest    # spielt die Kernpunkte in einem echten Client durch
python3 tools/make_textures.py # Texturen neu zeichnen
```
