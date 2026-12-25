# Crystalbound (Arbeitstitel)

Fabric-Mod für Minecraft Java 26.1.2 nach dem Dokument „Entwicklungsfaden: Minecraft-Mod mit eigenen Pals“.
Im Spiel ist alles auf Englisch, die Kreaturen heißen dort „Monsters“.

## Mit dem Prism Launcher testen

1. Im Prism Launcher **Instanz hinzufügen**, Version **26.1.2**, Mod-Loader **Fabric**.
2. Instanz **bearbeiten › Mods › Mods herunterladen**: **Fabric API** installieren.
3. Unter **Mods › Datei hinzufügen** die Datei `crystalbound-1.0.19.jar` auswählen.
4. Unter **Einstellungen › Java** muss **Java 25** eingestellt sein. Prism kann es selbst herunterladen.
5. Instanz starten und eine **neue Welt** anlegen, zum schnellen Ausprobieren mit erlaubten Cheats. In alten Welten gilt die neue Verteilung der Biome und Bauwerke nur für neu erzeugte Gebiete.

## Tasten

| Eingabe | Wirkung |
|---|---|
| Linksklick | Schlagfolge, der dritte Treffer ist stärker |
| Linksklick halten | schwerer Schlag, bricht die Haltung des Gegners |
| Rechtsklick halten | mit Schild blocken, nur mit Schwert oder Speer |
| I | den getragenen Rucksack öffnen und schließen |
| N | **Quick Stash**: Sachen in Kisten in der Nähe einräumen |
| Y (auf deutschen Tastaturen die Taste Z) | **Item Finder**: Gegenstände in Kisten in der Nähe suchen |
| Alt + Linksklick auf einen Platz | Platz sperren oder wieder freigeben |
| Linke Alt-Taste | ausweichen, ab dem Skill **Dash**: ein kurzer Satz mit violetten Nachbildern, kurz unverwundbar |
| H, V, G, X | vier Fähigkeiten, X erst mit dem **Bog Core** von Gulgrath |
| J | Buch mit Rezepten, Statpunkten und Skills |

Das Buch öffnet sich auch über den Kristall-Knopf im Inventar. Ein goldener Punkt am Knopf zeigt freie Punkte an.
Die Tasten lassen sich in den Steuerungs-Einstellungen unter „Crystalbound“ ändern. Wer schon mit einer älteren Version gespielt hat, behält seine gespeicherten Tasten. Die neuen Standardtasten gibt es dort mit „Zurücksetzen“.

## Weltkarte mit Diorama

Ist die Karten-Mod **Diorama** (getestet mit 0.15.1) installiert, ändert Crystalbound drei Dinge an ihrer Karte. Alles steht im Buch unter „Settings“ → „World map“ und ist von Anfang an eingeschaltet:

- Die Minikarte ist ausgeblendet, es gibt nur noch die Weltkarte (Taste M).
- Aufgedeckt wird nur der Chunk, in dem man steht, auf Wunsch mit einem Umkreis von bis zu 8 Chunks. Diese Karte liegt in eigenen Ordnern (`…-walked`) neben Dioramas Karte. Ausgeschaltet ist Dioramas eigene Karte unverändert wieder da.
- Spieler, Monster, Tiere und Gegenstände erscheinen nicht auf der Karte. Der eigene Pfeil und die Wegpunkte bleiben.

Außerdem zeigt die Karte alle **Waypoints** von Crystalbound, zwischen denen man reist: ein Kristall in der Farbe des Wegpunkts mit seinem Namen.

Passt eine andere Version von Diorama nicht, schaltet sich der betroffene Teil ab und schreibt eine Warnung ins Log.

## Schnelltest mit Cheats

```
/crystalbound xp 100000
/give @s crystalbound:nightbolt
/give @s crystalbound:stormlord_chestplate
/give @s crystalbound:reinforcing_forge
/give @s crystalbound:whisperfield_scroll
/give @s crystalbound:alpha_trail
/locate biome crystalbound:whisperfield
/locate biome crystalbound:lanternwood
/locate biome crystalbound:candlefen
/locate biome crystalbound:mist_marsh
/locate structure crystalbound:mist_marsh_arena
/summon crystalbound:gulgrath
```

`/crystalbound boss <Angriff>` lässt den nächsten Boss genau diesen Angriff ausführen und danach warten, `/crystalbound boss fight` lässt ihn wieder von selbst kämpfen.
Arenen, die eine ältere Version in einer Welt vergessen hat, werden beim nächsten Besuch gesucht und fehlende Teile nachgebaut. Steht in dem Gebiet etwas, das nicht zur Landschaft gehört, oder war dort länger jemand, bleibt alles, wie es ist. Das Log sagt, welcher Fall es war.
Weitere Befehle: `/crystalbound reset` (Fortschritt löschen), `/crystalbound resetstats` (Statpunkte zurück).

## Neu in 1.0

- **Drei Städte** mit Läden, Wachen und Hauptquartieren der Gilde, dazu Ränge, Aufträge und wachsende Dörfer.
- **Vier Stufen** für die ganze Ausrüstung und 36 Rezepte aus Material der zwölf Bosse der Geschichte.
- **Jeder Boss hat eine eigene Regel** und zerschlägt gesetzte Blöcke.
- **Der Nether** mit acht Gebäuden und fünf neuen Bossen.
- **Zehn Orte** in der Oberwelt, und Truhen, deren Inhalt zur Gefahr des Landes passt.
- **Herald of the Cosmos** als neuer Endkampf in drei Phasen: schwarzer Himmel, eine zerbrechende Arena und sechs Flügel.

Städte, neue Orte und Gebäude entstehen nur in neu erzeugtem Land. Am besten eine neue Welt anlegen.

## Was neu ist seit 0.8.1

- **Monsters sind Gegner.** Man fängt sie nicht mehr. Jede der 263 Arten hat eine von acht Rollen und kämpft entsprechend. Sie sind friedlich und wehren sich nur, wenn man sie angreift. Von selbst greifen sie erst an Orten mit Gefahrenlevel 30 oder mehr an, also auch im ganzen Nether und im End. Der Bonus in der Nacht zählt dafür nicht. Der Kult, der Boss der Mine und die Ziele von Aufträgen der Gilde greifen überall an.
- **Neuer Kampf** mit Schlagfolgen, schweren Schlägen, Haltung und Fokus.
- **Fünf Skill-Bäume** mit 50 Skills.
- **Reinforcing Forge** statt Verzaubern.
- **Welt nach Level:** Am Start ist es leicht, weiter draußen steigt und fällt die Gefahr in Wellen.
- **Elf neue Außenansichten** für die Arenen und **neun neue Bosse**.
- **Dörfer** mit acht eigenen Gebäuden, Auftragsbrett und sechs Berufen.
- **Die ersten drei neuen Biome** mit 15 neuen Monsters, eigenen Sets, Waffen und Accessoires.
- **Boss-Sets, Boss-Waffen, Relikte und Boss-Schilde** und zwei Plätze für Accessoires.

### Alte Spielstände

Ausgegebene Punkte fürs Fangen kommen zurück. Monsters im Team werden zu Material. Monsters, die in Kristallen lagen, sind verloren.
Bereits verzauberte Gegenstände behalten ihre Verzauberungen.

## Kampf

- **Fokus** (blaue Leiste rechts neben den Inventarplätzen) bezahlt Fähigkeiten. Jeder Treffer gibt 6, ein Ausweichen im letzten Moment 20, ein perfekter Block 10.
- **Bosse:** Vorbild sind die späten Bosse aus Elden Ring. Zwei bis drei Treffer besiegen dich, auf Schwierigkeit Normal, auch mit voller Ausrüstung vom Level des Bosses und 20 Herzen auf Level 50. Aus vollem Leben tötet kein einzelner Treffer. Bei den ersten Bossen sind es bis zu vier.
- Bosse halten mehr aus, als ihre Leiste zeigt: Von sehr starken Treffern zählt jeder weitere Schadenspunkt weniger. Attack hilft weiter, beendet einen Kampf aber nicht mehr in wenigen Schlägen.
- **Haltung** ist die zweite Leiste der Gegner. Ist sie leer, taumeln sie 3 Sekunden und nehmen 1,5-fachen Schaden.
- **Elemente:** Feuer > Pflanze > Erde > Blitz > Wasser > Feuer. Das stärkere Element macht 1,5-fachen Schaden. Es zählt das Element der Waffe oder der Fähigkeit.

| Waffe | Stärke | Schwerer Schlag |
|---|---|---|
| Schwert | ausgewogen | Hieb im Halbkreis |
| Speer | Reichweite, bricht Haltung am besten | Sturmstoß |
| Bogen | Entfernung | durchschlagender Pfeil (Linksklick halten) |
| Stab | Elementschaden aus der Ferne | aufgeladene Kugel |

Es gibt einen Stab für jedes Element. Schilde schützen nur nach vorne und kosten eigene Haltung. Wer genau im richtigen Moment blockt, verliert keine.

| Schildart | Hält ab | Perfekter Block |
|---|---|---|
| Buckler | nur Paraden: im richtigen Moment gehoben kein Schaden, sonst voller Schaden | die ersten 7 Ticks, danach senkt er sich und ruht 1 Sekunde |
| Kite Shield (auch der normale Schild) | 80 % | die ersten 5 Ticks |
| Tower Shield | 95 %, auch für Mitspieler dahinter | die ersten 3 Ticks |

## Die Geschichte

Zwölf neue Bosse warten in riesigen Hallen unter ihren Tempeln. Wer alle besiegt hat, bekommt einen Kompass zu einem letzten Tempel.

- Jeder Boss hat ein eigenes Biom. In etwa jedem dritten Gebiet dieses Bioms steht sein **Tempel**. Je nach Welt sind das vom Spawn aus etwa 700 bis 23.000 Blöcke. Jeder der zwölf Tempel ist ein eigenes Bauwerk, vom Leuchtturm bis zur Riesenschlange. Kommt man hinein, erscheint sein Name.
- Im Tempel führt eine **Wendeltreppe** hinunter in die Arena, bei den beiden Höhlentempeln (Horolith und Vhoor) ein Gang. Wer in die offene Mitte der Treppe springt, wird vom Licht getragen. Betritt man die Arena, erwacht der Boss und das Tor schließt sich.
- Diese Bosse sind viel größer als die anderen. Arme, Beine und Körper haben eigene Trefferflächen.
- In der Arena kann man Blöcke setzen, aber nichts von ihr abbauen, und der Boss zerschlägt, was im Weg steht. Wer hinunterfällt, kommt leicht verletzt an den Rand zurück. Stirbst du, steht dein Grab mit allen Sachen in der Arena; die Koordinaten stehen im Chat, und der Bergungskompass zeigt dorthin. Im Kampf gegen den Herald bekommst du alles beim Aufwachen zurück. Der Boss ist nach 10 Sekunden weg und das Tor wieder offen. Beim nächsten Betreten kämpft man von vorn.
- Jeder, der mitgekämpft hat, bekommt einen eigenen **Keystone**. Ein Licht in der Mitte führt zurück in den Tempel. Nach etwa 3 Minecraft-Tagen (1 Stunde Spielzeit) kommt der Boss wieder.

| Boss | Level | Biom | Besonderheit |
|---|---|---|---|
| Morrowick, the Last Lantern | 6 | Lanternwood | löscht die Laternen. Nur in ihrem Licht zählen Treffer voll, ein Schlag oder Rechtsklick zündet sie wieder an |
| Calligrave, the Unwritten King | 12 | Paper Isles | faltet sich zu Turm, Kranich, Krabbe und Klinge, später mit Papierkopien |
| Cervane, the Crownless Stag | 16 | Antler Forest | seine Geisterherde rennt durch markierte Bahnen |
| Mournhild, the Grave Warden | 22 | Gravewood | ruft gefallene Ritter aus Gräbern, drei Schläge schließen ein Grab |
| Tzakuru, the Jade Judge | 26 | Idol Jungle | trägt Elementmasken, die passende Gegenwaffe zerbricht sie |
| Horolith, the Stopped Hour | 29 | Clockwork Caves | wiederholt seine letzten drei Angriffe |
| Skaelor, the Sky Abbot | 33 | Cloudstep Peaks | schiebt und zieht mit Wind, später brechen die Plattformen |
| Vipressa, the Shed Queen | 36 | Serpent Mangroves | häutet sich, die alte Haut platzt giftig |
| Rosmarrow, the Red Knight | 39 | Bloodrose Thicket | Duell, seine Treffer heilen ihn, perfekte Blocks zwingen ihn auf die Knie |
| Lethewyn, the Drowned Memory | 42 | Soulwillow Valley | lässt Wasser steigen und dich eine Fähigkeit vergessen |
| Vhoor, the Voiceless | 46 | Silent Deep | völlig lautlos, nur Staub verrät die Angriffe |
| Orrevane, the Fallen Star | 50 | Starfall Crater | stürzt als Komet herab und zieht alle an sich, später ist die Arena dunkel |

**Der letzte Tempel** steht 10.000 bis 20.000 Blöcke vom Spawn entfernt. Ein Wächter bewacht das Tor. Zwölf Keystones öffnen das Portal, einer von jedem Boss. Andere Wege ins End gibt es nicht mehr. Dort wartet **Herald of the Cosmos**. Im dritten Teil des Kampfes zerbricht die Insel. Vor der großen Explosion hat man 6 Sekunden, um hinter einem der drei großen Felsen zu stehen. Wer fällt, verliert 4 Herzen und steht wieder auf dem nächsten Stück.

**Der Kult** lagert in der Wildnis, ab Danger Level 5: Schreine, kleine und große Lager und seltene Festungen. In den Dörfern verkauft die **Hunter Guild** den Hunter's Compass, der zu den Tempeln führt.

Die Häufigkeit der Tempel steht in `data/crystalbound/worldgen/structure_set/temples.json`.

```
/crystalbound story fight morrowick
/crystalbound story keystones
/crystalbound story compass
/crystalbound story temple
/crystalbound story reset
/locate structure crystalbound:temple_morrowick
```

## Regeln der Bosse

Kein Boss lässt sich mehr nur mit Ausweichen oder mit einem Trick schlagen.

- Höchstens jeder dritte Angriff kündigt sich mit einer Markierung am Boden an. Die anderen erkennt man an Haltung, Geräuschen, Licht oder Dingen in der Arena. Ein kurzer Hinweis erklärt jeden davon.
- Beim ersten Mal kommt jeder neue Angriff langsam und allein. Derselbe Angriff kommt nie zweimal hintereinander, außer es ist die Art des Bosses.
- Bosse zerschlagen gesetzte Blöcke. Danach stellt sich die Arena wieder her.
- Unter halbem Leben wird die Regel schwerer.
- Gegen Bosse der Geschichte macht das Element, das ihres schlägt, 1,5-fachen Schaden.

| Boss | Seine Regel | So nutzt man sie gegen ihn |
|---|---|---|
| Calligrave | schreibt ein Wort auf den Boden und blättert die halbe Arena um | durch die Tintenflecken laufen, das Wort ist durchgestrichen und er benommen |
| Cervane | jagt unsichtbar, nur seine Schritte sind zu hören | auf einen Geisterhirsch steigen und in ihn hineinreiten |
| Mournhild | begräbt dich, ihre Glocke findet jeden, der sich bewegt | sich mit Schlägen ausgraben; beim Läuten still stehen |
| Tzakuru | gibt Befehle und bestraft die Angriffsart, die du am meisten nutzt | dreimal gehorchen; Waffe, Schuss und Skill abwechseln |
| Horolith | hält Geschosse in der Luft an und dreht seinen langen Zeiger | über den Zeiger zu ihm hochlaufen |
| Skaelor | schickt Stürme über den Boden und wirft Gebetsperlen | mit dem Aufwind auf die Wolken; Perlen mit schweren Schlägen zurückschicken |
| Vipressa | versteckt sich unter fünf Häuten und zieht ihren Körper zusammen | die Haut treffen, die atmet; über ihren Körper springen |
| Lethewyn | nimmt dir Leben- und Skill-Anzeige und zeigt falsche Bilder | das ruhige Porträt treffen |
| Vhoor | schlägt dorthin, wo es am lautesten ist | schleichen oder still stehen, mit Geschossen ablenken |
| Orrevane | zieht Bruchstücke in eine Umlaufbahn und stürzt in sich zusammen | über die Stücke nach oben; hinter dem erkalteten Stern verstecken |
| Gulgrath | verschluckt dich | sein Herz von innen schlagen; Gasblasen vor seine Zunge bringen |
| Solareth | kämpft vom Morgen bis zum Abend, am Mittag brennt alles | in den Schatten; am Abend nimmt er mehr Schaden |
| Noctyrr | setzt den Boden unter Strom und jagt aus den Wolken | auf trockene Steine; abgebrochene Zacken als Blitzableiter aufstellen |

## Der Nether

Mit **Incendium** (eigener Download, nicht nötig) bekommt der Nether acht neue Biome. Benutzt werden nur die Biome: Gebäude, Monster und Waffen von Incendium bleiben weg, auch ohne extra Datapack. Ohne Incendium stehen die Gebäude in den passenden Biomen von Minecraft.

| Gebäude | Biom mit Incendium | ohne Incendium | Was drin ist |
|---|---|---|---|
| Drowned Refinery | Toxic Heap | Nether Wastes | Rohre, Kessel, drei Ventile. **Vatmother** |
| White Conservatory | Quartz Flats | Nether Wastes | Konzertsaal mit Klangrätseln. **Achroma** |
| Huntsman’s Lodge | Withered Forest | Warped Forest | Trophäen, Käfige, Fußspuren. **Morthane** |
| Chainworks | Volcanic Deltas | Basalt Deltas | Schmieden über Lava, bewegte Ketten. **Pyrrhex** |
| Hanging Palace | Inverted Forest | Crimson Forest | steht auf dem Kopf. **Nadirra** |
| Ash Caravan | Ash Barrens | Basalt Deltas | der Geist eines Händlers verkauft ein seltenes Rezept |
| Bone Bridge | Infernal Dunes | Soul Sand Valley | Zollwächter, Truhen in den Pfeilern |
| Weeping Shrine | Weeping Valley | Crimson Forest | keine Monster, heilt einmal am Tag, seltene Rezepte |

Jedes steht etwa einmal pro 1800 × 1800 Blöcke seines Bioms. Die **Nether Map** der Hunter Guild (14 Smaragde) zeigt das nächste.

Ihre Bosse stehen still in ihren Hallen und erwachen, wenn du hereinkommst.

| Boss | Level | So schlägst du ihn |
|---|---|---|
| Vatmother, the Boiling Brood | 36 | Hebel öffnen Abflüsse, die ihre Teile wegspülen |
| Achroma, the White Choir | 38 | ihre Melodie an den Säulen nachspielen |
| Morthane, the Hollow Huntsman | 40 | den Spuren folgen und von hinten zuschlagen |
| Pyrrhex, the Chained Forge | 42 | die glühende Waffe auf dem Amboss zerschlagen |
| Nadirra, the Upside Queen | 44 | im richtigen Moment springen und von oben treffen |

Einstellung **Calm camera**: das Bild dreht sich nicht mit, wenn Nadirra oben und unten vertauscht, und neigt sich beim Ausweichen nicht.

## Beute und Skills

- Vier von zehn Monsters geben eine **Essenz** ihres Elements, Alphas zwei bis drei. In Truhen liegt keine. Dazu kommt oft ein Nebenmaterial (Hide, Claw, Shell, Feather, Silk, Bone, Sap, Core Dust) und ab Level 15 selten einen **Memory Shard**.
- Level 2 kostet 40 XP (20 Baumstämme), jedes weitere 80 XP und 40 XP je Level, das man schon hat. Baumstämme und Erze geben 2 XP, Stein 1, ein Monster 10 bis 20.
- Der erste Sieg über eine Art bringt zusätzliche Erfahrung (20 XP und 2 je Level des Monsters, höchstens 80) und das Rezept für ihr eigenes Gericht oder ihren eigenen Trank.
- Pro Level gibt es 1 Skillpunkt, 2 Rezeptpunkte und 2 Statpunkte.
- Ein höheres Level allein macht dich nicht stärker: Der Schaden kommt von der Waffe in der Hand, auch bei Skills. Jeder Statpunkt in Attack gibt 4 % mehr Schaden, höchstens 120 % mit 30 Punkten.
- Jeder Boss hinterlässt jedem, der mitgekämpft hat, ein **Book of Recipe Points**: benutzen gibt 2 Rezeptpunkte.
- Selten liegt ein **Book of Stat Points** (1 Statpunkt) oder ein **Book of Skill Points** (1 Skillpunkt) dabei. Die Chance steigt gleichmäßig mit dem Level des Bosses: Statpunkt 5 % bei Level 5 bis 20 % bei Level 50, Skillpunkt 3 % bis 12 %. Loot Luck erhöht beides. Mehr Punkte, als man ausgeben kann, gibt es nicht.
- Dazu bekommt jeder **Essenz** eines Elements, das zum Boss passt: 3 bis 4 bei den ersten Bossen, 6 bis 7 auf Level 50, 6 bis 10 bei den beiden Drachen. Bosse ohne eigenes Element geben ein zufälliges.
- Skills der Stufe III brauchen den Kern und 5 Material eines bestimmten Bosses. Jeder Boss außer Gulgrath öffnet einen davon.

## Reinforcing Forge

Verzaubern, verzauberte Bücher und verzauberte Beute gibt es nicht mehr. Die Forge kann drei Dinge:

- **Verstärken** bis +10, gelingt immer. Waffen +4 % Schaden pro Stufe, Rüstung +3 %, Schilde kosten 3 % weniger Haltung. Stufe n braucht Level 5 × n und n + 1 Essenzen, ab +6 dazu ein Boss-Material.
- **Reparieren** mit Essenz, 20 % pro Stück.
- **Aufsätze** für Werkzeuge: **Gentle Fitting** baut Blöcke ganz ab wie Behutsamkeit, **Prospector Fitting** bringt mehr Erz wie Glück III.

## Stufen der Ausrüstung

Jede Waffe, Rüstung, jeder Schild und jedes Accessoire hat eine von vier Stufen.

| | Common | Rare | Epic | Legendary |
|---|---|---|---|---|
| Ausrüstung der Biome | Level 1–16 | 17–30 | 31–50 | – |
| Ausrüstung der Bosse | – | Level 5–16 | 20–30 | ab 33, auch Nether |
| Stärker um | – | 10 % | 20 % | 35 % |
| Herstellen | Werkbank | Reinforcing Forge | Reinforcing Forge | Meisterschmied in Cairnhold |
| Zusätzlich nötig | – | 2 makellose Teile | 1 Boss-Kern, 4 makellose Teile | 1 Crown Fragment, 2 verschiedene Boss-Kerne, 6 makellose Teile |

- In der Reinforcing Forge öffnet der Knopf **Gear** die Rezepte für Rare und Epic.
- Der Meisterschmied kann ein Lieblingsstück auf die nächste Stufe heben (ab Level 17, 31 und 33). Aussehen, Wirkung und Schmiedestufen bleiben.
- Rezepte eines Bosses öffnen sich mit dem ersten Sieg über ihn und kosten keine Punkte.
- Ein Legendary-Teil auf +0 ist schwächer als ein gleich hohes Epic-Teil auf +10.

Jeder Sieg über einen Boss der Geschichte bringt 3–5 Stück seines Materials und manchmal ein Crown Fragment:

| Boss | Material | Waffe oder Schild | Accessoire | Drittes Rezept |
|---|---|---|---|---|
| Morrowick | Undying Wick | Lampkeeper's Pike | Keeper's Light | Warding Lantern |
| Calligrave | Unwritten Page | Quill Blade | Bookmark | Paper Glider |
| Cervane | Broken Tine | Ghost Antler Bow | Herd Charm | Ghost Stag Saddle |
| Mournhild | Warden's Nail | Coffin Lid | Grave Bell | Keeping Gravestone |
| Tzakuru | Mask Splinter | Five-Faced Staff | Verdict Bead | Five Masks |
| Horolith | Stopped Cog | Minute Hand | Spare Minute | Clock of the Long Night |
| Skaelor | Prayer Bead | Gale Staff | Cloud Sandal | Wind Charm |
| Vipressa | Shed Scale | Twin Fang | Second Skin | Serpent Antidote |
| Rosmarrow | Red Steel | Duelist's Rose | Knight's Oath | Banner of Victories |
| Lethewyn | Drowned Tear | Willow Veil | Memory Pearl | Memory Mirror |
| Vhoor | Quiet Bone | Silent Bow | Dust Ring | Muffled Boots |
| Orrevane | Star Core | Falling Star | Small Sun | Starfire Brazier |

## Boss-Ausrüstung

| Boss | Set und Bonus mit allen vier Teilen | Waffe | Relikt |
|---|---|---|---|
| Gulgrath | **Bogmaw**: im Wasser laufen wie an Land, kaum Rückstoß | **Tonguelash** (Speer): jeder dritte Treffer zieht den Gegner heran | **Lantern Rod**: zieht Beute heran |
| Vespergong | **Shriek**: Ausweichen stößt Gegner mit einem Schrei zurück | **Echobow** (Bogen): schwere Schüsse hallen auf bis zu drei weitere Gegner über | **Silent Chime**: nach dem Ausweichen 3 Sekunden unhörbar |
| Cindrak | **Ash King**: wer dich schlägt oder beißt, brennt | **Crownbrand** (Schwert, Feuer): jeder dritte Treffer zündet alle Gegner in der Nähe an | **Living Slag**: Haltung füllt sich doppelt so schnell |
| Mycelia | **Matron**: Gift wirkt nicht, jeder Sieg heilt 2 Herzen | **Sporecaller** (Stab, Pflanze): schwere Kugeln vergiften die Umgebung | **Spore Child**: ein Pilzkind lenkt Gegner ab, alle 20 Sekunden |
| Prismara | **Weaver**: 15 % mehr Schaden an verlangsamten Gegnern | **Shardweaver** (Bogen, Erde): schwere Schüsse spannen ein Netz, das verletzt und bremst | **Sixth Eye**: ein Licht zeigt die schwache Seite, von dort 25 % mehr Schaden |
| Ossuron | **Colossus**: 3 Herzen mehr, kein Rückstoß | **Bonepillar** (Speer, Erde): jeder dritte Treffer wirft Gegner in die Luft | **Still Heart**: überlebt mit halbem Herz, alle 5 Minuten |
| Karkathel | **Drowned Keep**: unter Wasser atmen, Blocken kostet ein Drittel weniger Haltung | **Keeptide** (Schwert, Wasser): jeder dritte Treffer schickt eine Welle | **Tiny Temple**: fängt alle 30 Sekunden einen Treffer ab |
| Hrimgard | **Tusk**: jeder dritte und jeder schwere Treffer friert fest | **Hrimtusk** (Speer, Wasser): schwere Treffer zerspringen zu Eissplittern | **Frozen Breath**: wer dich schlägt oder beißt, wird langsam |
| Nihilex | **Hollow**: 2 Sekunden nach dem Ausweichen 35 % mehr Schaden | **Gazebreaker** (Stab): schwere Kugeln gehen durch alle Gegner dahinter | **Fifth Hand**: dritter Platz für Accessoires |
| Solareth | **Sunfire**: kein Feuerschaden, 10 % mehr Schaden an brennenden Gegnern | **Daybreak** (Bogen): schwere Pfeile explodieren in Licht | **Halo Shard**: Feuer heilt dich |
| Noctyrr | **Stormlord**: 10 % schneller, Ausweichen trifft Gegner mit Blitzen | **Nightbolt** (Schwert): jeder dritte Treffer ruft Blitze | **Bolt Prong**: Blitze laden Fokus auf |
| Vatmother | **Brood**: jeder fünfte Treffer, den du abbekommst, lässt einen Schleim für dich kämpfen | **Vat Ladle** (Stab, Pflanze): hinterlässt kochende Pfützen | **Drain Valve**: nimmt alle 20 Sekunden eine schlechte Wirkung weg |
| Achroma | **White Choir**: Treffer im Takt machen 15 % mehr Schaden | **Tuning Blade** (Schwert, Blitz): jeder Treffer ein höherer Ton, der letzte trifft alle | **Metronome**: nennt den Angriff eines Bosses, sobald er beginnt |
| Morthane | **Huntsman**: nach 3 Sekunden Stillstehen kaum zu sehen | **Huntsman’s Bow** (Bogen): ein Glanz, dann ein sehr starker Schuss | **Hound Whistle**: ein Wurzelhund für 15 Sekunden |
| Pyrrhex | **Chained Forge**: schwere Treffer erhitzen die Waffe, bis zu 20 % mehr Schaden | **Four-Link Spear** (Speer, Feuer): zieht Gegner heran | **Furnace Heart**: 10 Sekunden kein Schaden durch Lava |
| Nadirra | **Upside**: kein Fallschaden | **Ceiling Staff** (Stab, Erde): wirft Gegner nach oben | **Upside Crown**: 5 Sekunden an der Decke laufen |

Rüstungsteile kosten je 6 Boss-Material im üblichen Muster (Hose: zwei Spalten mit drei Reihen, Stiefel: ebenso mit Lücke in der Mitte), Brustteil und Waffe brauchen dazu ein **Crown Fragment** in der Mitte.
Die Waffen der fünf Bosse aus dem Nether brauchen dazu ein Material eines anderen von ihnen.
Das Fragment fällt mit 40 %, spätestens beim vierten Sieg, das Relikt mit 15 %, spätestens beim achten.
Drei Bosse geben auch einen Schild her (6 Boss-Material und 1 Crown Fragment):

| Schild | Art | Boss | Wirkung |
|---|---|---|---|
| Slag Bulwark | Kite Shield | Cindrak | speichert geblockten Schaden, der nächste schwere Schlag gibt ihn als Feuer zurück |
| Temple Gate | Tower Shield | Karkathel | einmal pro Minute bricht eine Welle aus, statt dass die Deckung fällt |
| Ivory Wall | Tower Shield | Hrimgard | blockt alle 30 Sekunden sogar einen roten Angriff |

Relikte kommen in die zwei neuen Plätze neben der Spielfigur im Inventar, oder man zieht sie mit Rechtsklick an.

## Rucksäcke

Fünf Größen, jede mit eigenem Aussehen auf dem Rücken. Getragen wird genau einer, im eigenen Platz rechts neben dem Schild. Nur dieser lässt sich öffnen: mit **I** oder per Rechtsklick auf den Platz im Inventar.

| Rucksack | Plätze | Rezept ab | Zutaten |
|---|---|---|---|
| Satchel | 9 | Start (kostenlos, ohne Werkbank) | 2 Faden, 2 Leder |
| Wanderer's Pack | 18 | Level 3, 1 Punkt | Satchel, 4 Faden, 3 Leder, 1 Wolle |
| Explorer's Pack | 27 | Level 6, 1 Punkt | Wanderer's Pack, 5 Leder, 1 Truhe, 2 Eisen |
| Expedition Pack | 36 | Level 10, 1 Punkt | Explorer's Pack, 4 Hide, 2 Wolle, 2 Eisen |
| Behemoth Pack | 54 | Level 15, 1 Punkt | Expedition Pack, 4 Hide, 2 Wild Bone, 1 Essenz, 1 Truhe |

- Der Inhalt bleibt im Gegenstand, auch beim Aufrüsten. Rucksäcke und Shulkerkisten passen nicht hinein.
- Beim Tod kommt der Rucksack mit ins Grab, mit `keepInventory` bleibt er an.

### Lager

- **Quick Stash** (N oder der Knopf mit dem Pfeil): Was in Inventar und Rucksack liegt, kommt in Kisten im Umkreis von 16 Blöcken, die schon etwas davon enthalten. Schnellleiste, Rüstung und gesperrte Plätze bleiben. Die Kisten leuchten kurz auf.
- **Sortieren:** Der Knopf mit den Linien sortiert Kiste, Rucksack, Bank oder Inventar: erst Werkzeuge und Waffen, dann Blöcke, dann der Rest.
- **Sperren:** Alt + Linksklick auf einen Platz im Inventar oder Rucksack. Ein kleines Schloss zeigt es an, Einräumen und Sortieren lassen ihn in Ruhe.
- **Item Finder** (Y): zeigt alles, was in Kisten im Umkreis von 32 Blöcken liegt, auch in Shulkerkisten darin. Ein Klick lässt die richtigen Kisten 30 Sekunden durch Wände leuchten, mit Anzahl.
- **Suche in Kisten:** Tippe oben in der Kiste einen Namen ein (oder Strg + F), alles andere wird dunkel.
- Das gilt für Kisten, Fässer und Shulkerkisten. Beutekisten, die noch niemand geöffnet hat, und die Kisten der Städte zählen nicht mit.

## Gräber

Wenn du stirbst, steht dort ein Grab mit allem, was du dabeihattest. Die Stelle steht im Chat, und der Bergungskompass zeigt hin. Ein Klick (links oder rechts) legt alles wieder genau dorthin, wo es war: Leiste, Rüstung, Zweithand und Rucksack. Das geht überall, auch in den geschützten Städten und Tempeln. Was du inzwischen eingesammelt hast, rückt zur Seite.

- Stirbst du in einer Boss-Arena, steht das Grab dort, wo du gestorben bist, auf dem Boden der Arena. Der Boss kann es nicht zerstören, und es bleibt, bis du es holst. Außerhalb der Arenen steht es nie in Lava oder unter Wasser, und wer aus der Welt fällt, findet es auf festem Boden.
- Die Erfahrung von Minecraft fällt wie immer zu Boden. Trägst du einen **Keeping Gravestone** bei dir, bewahrt das Grab sie vollständig auf.
- Im letzten Kampf gegen den Herald bekommst du alles beim Aufwachen zurück, ohne Grab.

## Wegpunkte

Der **Waypoint** (Rezept ab Level 3, 1 Punkt; 2 Essenzen und 5 Bruchsteine ergeben zwei) bekommt beim Setzen einen Namen und eine von acht Farben. Ein Rechtsklick öffnet das Buch mit allen Wegpunkten:

- **Travel** bringt dich nach zwei Sekunden zu jedem anderen, auch in andere Dimensionen. Ein Treffer oder Weggehen bricht ab.
- **Marker** zeigt Kristall, Name und Entfernung im Bild, am Rand mit Pfeil, wenn der Wegpunkt nicht im Blick ist. Für jeden einzeln abschaltbar.
- Kein Reisen im Bosskampf. In Arenen, Tempeln und auf der Hauptinsel des Endes lässt sich keiner setzen.
- Abbauen entfernt den Wegpunkt, der Block fällt heraus.

## Welt nach Level

Am Start ist die Gegend höchstens Level 3, bis 10.000 Blöcke Entfernung kann sie auf 50 steigen. Leichte Gebiete gibt es auch weit draußen.
Höhlen liegen 5 Level über der Oberfläche, der Nether hat Level 35 bis 44, das End 45 bis 50.

| Biom | Level | Arena | Boss |
|---|---|---|---|
| Mist Marsh | 5 | versunkene Tempelruine | **Gulgrath** |
| Echo Canyon | 10 | Amphitheater mit riesigen Hörnern und Glocken | **Vespergong** |
| Ash Basin | 15 | Vulkankrater mit Lavafällen | **Cindrak** |
| Glowshroom Hollow | 20 | Ring aus Riesenpilzen | **Mycelia** |
| Crystal Forest | 25 | aufgebrochene Druse | **Prismara** |
| Titan Boneyard | 30 | Brustkorb und Schädel eines Titanen | **Ossuron** |
| Sunken Kingdom | 35 | Schlossruine im Meer | **Karkathel** |
| Glacier Crown | 40 | Eiskrone aus zwölf Zacken | **Hrimgard** |
| Void Rift | 45 | zerbrochene schwebende Insel | **Nihilex** |
| Elder Grove | 50 | zwölf Urbäume mit Baumhäusern | **Solareth** |
| Storm Reef | 50 | Felsnadeln und Leuchtturm | **Noctyrr** |

Ein Mist Marsh liegt immer in der Nähe des Starts. Die Kampffläche ist überall gleich: 93 Blöcke breit, acht Säulen, Altar in der Mitte.

## Orte unterwegs

Zwischen den großen Orten stehen zehn neue Bauten, jeder mit einer kleinen Aufgabe. Sie sind selten: Jede Art kommt etwa alle 2000 bis 5000 Blöcke vor. Auch die Bauwerke in den neuen Biomen stehen weit auseinander.

| Ort | Was dort passiert |
|---|---|
| Fallen Watchtower | hinaufklettern und drei Orte auf der Karte markieren |
| Hunter’s Rest | Auftrag der Gilde: ein Monster in der Nähe jagen |
| Sunken Caravan | nach der Ladung tauchen und sie in ein Dorf bringen |
| Toll Bridge | den Banditen Zoll zahlen oder kämpfen |
| Old Battlefield | nachts drei Wellen der Gefallenen überstehen |
| Windmill Farm | die Farm befreien, dann verkauft der Bauer billiges Essen |
| Star Observatory | im Teleskop den Stern über einem Tempel finden |
| Forgotten Mine | der Digger of the Deep am Ende der Höhle |
| Giant’s Table | in einem riesigen Zimmer nach oben springen |
| Smuggler’s Den | Schwarzmarkt gegen Medaillen, unter einem Schuppen |

**Truhen:** Je gefährlicher das Land, desto besser der Inhalt. Das gilt auch für die Bauten von Minecraft. Die Tabelle gilt für den einen guten Platz jeder Truhe: ein Rezept, Material eines Bioms oder ein Legendary-Material. Waffen, Rüstung, Accessoires der Mod und Essenz liegen in keiner Truhe. Die stellt man her oder gewinnt sie von Bossen.

| Gefahr | Common | Rare | Epic | Legendary-Material |
|---|---|---|---|---|
| 1–10 | 88 % | 12 % | – | – |
| 11–25 | 65 % | 30 % | 5 % | – |
| 26–40 | 40 % | 42 % | 17 % | 1 % |
| 41–50 und Nether | 20 % | 45 % | 32 % | 3 % |

## Neue Biome

| Biom | Level | Wo | Monsters | Alpha |
|---|---|---|---|---|
| Whisperfield | 1–4 | zwischen Ebenen und Wäldern | Pufflet, Gossipeep, Hushhare, Loamling | **Windmother** |
| Lanternwood | 2–6 | zwischen Ebenen und Wäldern | Wickwing, Barkmask, Glimmerimp, Mossknight | **Lampbearer** |
| Candlefen | 4–8 | wo sonst Sümpfe sind | Waxwalker, Fenlure, Drownbell, Reedwitch | **Wickfather** |
| Ribbon Rivers | 4–9 | zwischen Ebenen und Wäldern | Ribboneel, Pebblepriest, Bridgeback, Droplancer | **Springsovereign** |
| Petalfall Vale | 5–10 | in Bergen und auf Bergwiesen | Petaldancer, Pollenmonk, Thornsworn, Cherubrook | **Hanamori** |
| Amber Steppe | 7–12 | wo sonst Savannen und Wüsten sind | Sunstrider, Amberborn, Dustdjinn, Grassserpent | **Khanhoof** |
| Shellsong Coast | 3–7 | im Meer, mit Sandbänken und riesigen Muscheln | Conchorus, Foamfoal, Sandwright, Gullwraith | **Pearlempress** |
| Chime Hollows | 9–13 | in Bergen und auf Bergwiesen | Gongling, Fluteworm, Echotwin, Drumgolem | **Maestrix** |
| Moonsnow Fields | 9–14 | wo sonst Taiga und Schnee sind | Craterkit, Moonmoth, Snowmute, Tidewolf | **Selenarch** |
| Paper Isles | 10–16 | im Meer, Inseln aus gefaltetem Papier | Origamanta, Inkscribe, Cutoutlaw, Tomecrab | **Thousandfold** |
| Witchroot Mire | 11–16 | wo sonst Sümpfe sind | Cauldronkin, Hexhand, Poppetling, Mirecrone | **Coventree** |
| Antler Forest | 12–17 | wo sonst Taiga und Schnee sind | Tinehound, Velvetwight, Runebuck, Pinebeard | **Hornfather** |
| Kiln Barrens | 14–18 | wo sonst Savannen und Wüsten sind | Urnborn, Bellowsaur, Glazeguard, Cindercherub | **Motherkiln** |
| Mirage Sea | 15–21 | wo sonst Savannen und Wüsten sind | Duneleviathan, Fatamorgana, Glasscorpion, Sailjinn | **Sphinxling** |
| Kite Highlands | 16–20 | in Bergen und auf Bergwiesen | Tetherghast, Galeharpy, Stonekite, Cloudshepherd | **Vanelord** |
| Rootlight Caverns | 17–22 | unter der Erde, wo sonst üppige Höhlen und Tropfsteinhöhlen sind | Veincrawler, Glowgnome, Spelunkhag, Mycelord | **Heartroot** |
| Dream Meadow | 19–23 | zwischen Ebenen und Wäldern, die Hügel sind schlafende Riesen | Lullalamb, Teddygeist, Pillowisp, Marionyx | **Nightmarezzo** |
| Gravewood | 20–25 | zwischen Ebenen und Wäldern, in den Stämmen sind Türen | Doorwraith, Ravenscribe, Mournoak, Lichenknight | **Sexton** |
| Idol Jungle | 21–27 | wo sonst Sümpfe und Dschungel sind | Totemtrio, Quetzaling, Vinepriest, Panthergeist | **Sunken Idol** |
| Bubble Marsh | 22–26 | wo sonst Sümpfe und Dschungel sind | Bubblebard, Popgoblin, Snailcastle, Mirrornewt | **Worldinabottle** |
| Mirror Lakes | 24–28 | wo sonst Wiesen und Wälder sind | Reflectra, Prismhart, Undertwin, Silverknight | **Narcissara** |
| Clockwork Caves | 25–30 | unter der Erde, wo sonst üppige Höhlen und Tropfsteinhöhlen sind; zwischen stehen gebliebenen Zahnrädern und Pendeln | Tickmite, Cuckoonight, Rustcantor, Pendulion | **Chronomancer** |
| Aurora Shelf | 26–31 | wo sonst Taiga und Schnee sind | Curtainwraith, Icevalkyr, Glimmerseal, Runeglacier | **Borealis** |
| Saffron Mesas | 28–34 | wo sonst Savannen und Wüsten sind | Dyedervish, Vulturoyal, Stackskull, Spicewyrm | **Caravanghost** |
| Giant's Garden | 29–33 | wo sonst Wiesen und Wälder sind | Aphidlancer, Weedtyrant, Pumpqueen, Snailmason | **Scarecolossus** |
| Cloudstep Peaks | 30–35 | wo sonst Berge sind | Nimbusmonk, Skyscale, Peakoracle, Stairgolem | **Jadegryph** |
| Abyss Gardens | 31–37 | im Meer | Anemoknight, Lanternbride, Hydrocherub, Trenchwyrm | **Gardenmaw** |
| Serpent Mangroves | 32–37 | wo sonst Sümpfe und Dschungel sind | Gorgonette, Fangtree, Nagadancer, Shedskin | **Ourobora** |
| Sunken Library | 34–38 | im Meer, Riffe aus Bücherregalen | Quillfish, Folioray, Drowned Scholar, Shelfcrab | **Archivist Eel** |
| Ember Orchard | 35–40 | wo sonst Savannen und Wüsten sind | Coalreaper, Phoenling, Smokedryad, Cinderbull | **Orchardking** |
| Bloodrose Thicket | 36–41 | wo sonst Wiesen und Wälder sind | Rosevampire, Thornbeast, Bleeding Heart, Rosewindow | **Countess Briar** |
| Twilight Reach | 37–42 | wo sonst Wiesen und Wälder sind | Shadetailor, Halfsun, Longshade, Duskmare | **Eclipsar** |
| Frostglass Spires | 39–43 | wo sonst Taiga und Schnee sind | Glasswyrmling, Frozen Hussar, Chandelierm, Winterwidow | **Queen Vitrea** |
| Soulwillow Valley | 40–44 | wo sonst Sümpfe sind | Ferryman, Willowmaid, Memorimp, Koiphantom | **Grandmother Willow Wisp** |
| Silent Deep | 42–47 | unter der Erde, wo sonst üppige Höhlen und Tropfsteinhöhlen sind | Earless, Mutebell, Dustseraph, Tombsnail | **The Unheard** |
| Thunder Steps | 41–45 | wo sonst Berge sind | Raijack, Volthydra, Stepgiant, Anvilcloud | **Stormroc** |
| Shattered Moor | 44–48 | wo sonst Taiga und Schnee sind | Crackwalker, Orbitoad, Halfking, Moorbanshee | **Paradox** |
| Starfall Crater | 45–50 | wo sonst Wüste und Savanne sind; nachts fallen Sterne und lassen Sterneneisen liegen | Cometcolt, Constellor, Meteorgolem, Nebulynx | **Astraeon** |
| Worldroot | 47–50 | wo sonst Wiesen und Wälder sind, zwischen haushohen Wurzeln | Leafsamurai, Rootoracle, Dewseraph, Barktitan | **Ratatosk Rex** |
| Tempest Crown | 47–50 | im Meer, mit Inseln, Wracks und Wasserhosen | Tideshogun, Galewitch, Shipwraith, Lightningjelly | **Leviatide** |

| Biom | Set | Waffen | Accessoire |
|---|---|---|---|
| Whisperfield | **Whisper**: 5 % schneller auf Gras | **Parasol Saber**: jeder dritte Treffer hebt den Gegner hoch. **Rumor Bow**: Pfeile springen auf einen zweiten Gegner über | **Wish Locket**: 5 % mehr XP |
| Lanternwood | **Lantern**: leuchtet im Dunkeln | **Wick Wand**: Kugeln zünden an. **Masked Spear**: jeder dritte Stich trifft doppelt. Dazu der Schild **Mask Buckler**: ein perfekter Block blendet 3 Sekunden | **Guiding Lamp**: Funken fliegen zu Truhen in der Nähe |
| Candlefen | **Fenwalker**: Gegner bemerken dich später | **Candlebrand**: nach einem schweren Treffer brennen die nächsten fünf. **Lurebow**: schwere Schüsse locken Gegner an | **Vigil Candle**: zeigt versteckte Gegner und Fallen |
| Ribbon Rivers | **Riverbound**: Skills im Regen 10 % schneller wieder bereit | **Ribbon Rapier**: der dritte Treffer reicht 1,5 Blöcke weiter. **River Crook**: jeder Treffer heilt Mitspieler und Haustiere in der Nähe um 4 %. Dazu der Schild **Keystone Shield**: kein Rückstoß beim Blocken | **Spring Band**: Ausweichen löscht Feuer |
| Petalfall Vale | **Petalguard**: Ausweichen hinterlässt Blüten, die Gegner 2 Sekunden blenden | **Bloom Foil**: schlägt 20 % schneller. **Honeyed Bow**: Pfeile verlangsamen | **Spring Prayer**: Nahrung heilt 20 % mehr |
| Amber Steppe | **Steppe**: Sprinten macht nur halb so hungrig | **Sunwheel Spear**: jeder dritte Stich zündet an. **Resin Blade**: Treffer verlangsamen | **Khan's Tooth**: 5 % mehr Schaden bei vollem Leben |
| Shellsong Coast | **Tidesong**: 20 % schneller schwimmen | **Siren Staff**: Kugeln verlangsamen. **Foamlance**: ein schwerer Stich hinterlässt eine Welle, die Gegner wegspült | **Pearl Diadem**: 30 Sekunden länger tauchen |
| Chime Hollows | **Resonance**: Schall stößt dich nicht zurück | **Resonant Edge**: bricht die Haltung eines Gegners, sind alle um ihn herum auch betäubt. **Flutebow**: Pfeile gehen durch zwei Gegner. Dazu der Schild **Gong Buckler**: ein perfekter Block verletzt alle um dich herum | **Echo Bell**: perfektes Ausweichen gibt 5 Fokus mehr |
| Moonsnow Fields | **Moonsnow**: Du erfrierst nie | **Crescent Saber**: nachts 10 % mehr Schaden. **Lunar Rod**: Kugeln wachsen im Flug, bis zu 50 % mehr Schaden aus der Ferne | **Moon Locket**: 8 % mehr Schaden gegen verlangsamte Gegner |
| Paper Isles | **Origami**: 30 % weniger Fallschaden | **Foldblade**: ein schwerer Treffer klappt es um, lang reicht es 1,5 Blöcke weiter, kurz schlägt es 25 % schneller. **Calligraph Staff**: Kugeln ziehen eine Tintenlinie, die alle darauf verletzt | **Folded Compass**: zeigt beim Schleichen den Weg zur nächsten passenden Arena |
| Witchroot Mire | **Hexbound**: Gift wirkt nur halb so lange | **Brewstaff**: jede Kugel hat ein zufälliges Element. **Grasping Spear**: ein schwerer Stich zieht Gegner heran | **Hex Charm**: vergiftete Monsters geben 50 % mehr Essenz |
| Antler Forest | **Antlerguard**: 15 % mehr Haltung | **Tine Longspear**: ein schwerer Stich lässt bluten. **Velvet Bow**: wer dich noch nicht bemerkt hat, weiß 2 Sekunden lang nicht, wer geschossen hat | **Hunt Horn**: Monsters, die 5 Level unter dir sind, greifen nicht mehr von selbst an |
| Kiln Barrens | **Terracotta**: heißer Boden und Feuer, in dem du stehst, verbrennen dich nicht (Lava schon) | **Kilnfire Sword**: ein schwerer Treffer hinterlässt 3 Sekunden lang Glut. **Bellows Staff**: bläst beim Aufladen einen Feuerstrahl. Dazu der Schild **Glazed Shield**: halber Feuerschaden beim Blocken | **Potter's Ring**: Verstärken kostet eine Essenz weniger |
| Mirage Sea | **Mirage**: nach dem Ausweichen 1,5 Sekunden unsichtbar | **Dunebreaker**: beim schweren Ausfallschritt duckst du dich unter Angriffen weg. **Mirage Bow**: neben jedem Pfeil fliegt ein zweiter mit 40 % Schaden | **Oasis Eye**: Second Wind heilt 25 % mehr |
| Kite Highlands | **Skybound**: halber Fallschaden | **Tether Spear**: ein schwerer Stich wirft ihn 14 Blöcke weit, dann kommt er zurück und trifft noch einmal. **Galebow**: Pfeile fallen nicht | **Wind Knot**: Double Jump 40 % höher |
| Rootlight Caverns | **Rootlight**: Sicht im Dunkeln | **Rootpiercer**: jeder dritte Stich hält den Gegner eine Sekunde fest. **Gleamrod**: Kugeln teilen sich beim Einschlag in drei kleine | **Glowvein Pin**: Heilung wirkt 12 % stärker |
| Dream Meadow | **Dreamer**: Langsamkeit, Übelkeit, Blindheit und Dunkelheit wirken nicht | **Slumber Staff**: jeder fünfte Treffer schläfert 3 Sekunden ein, nur Bosse nicht. **Stitchblade**: jeder Sieg heilt 8 % des Lebens | **Dreamcatcher**: alle 2 Sekunden 1 Fokus |
| Gravewood | **Gravewood**: Schleichen ist viel schneller | **Threshold Blade**: Treffer von hinten machen 30 % mehr Schaden. **Raven Bow**: ein schwerer Schuss markiert 10 Sekunden lang, Pfeile fliegen von selbst zu markierten Gegnern | **Raven Eye**: zeigt Gegner bis 20 Blöcke weit durch Wände |
| Idol Jungle | **Jade**: 10 % weniger Schaden von Fähigkeiten der Monsters und von Bossen | **Totem Staff**: drei Kugeln verschiedener Elemente auf einmal. **Plumed Spear**: der Sturmstoß geht in der Luft dorthin, wohin man schaut | **Idol Bead**: taumelnde Gegner taumeln eine Sekunde länger |
| Bubble Marsh | **Bubbleguard**: eine Blase fängt alle 20 Sekunden einen Treffer ab | **Bubble Wand**: Kugeln schließen Gegner 1,5 Sekunden lang ein, denselben höchstens alle 6 Sekunden. **Popping Bow**: Pfeile platzen und verletzen alle daneben. Dazu der Schild **Castle Gate** (Tower Shield): schützt Mitspieler bis 5 Blöcke dahinter | **Bubble Ring**: Skills kosten 5 % weniger Fokus |
| Mirror Lakes | **Reflection**: jedes zehnte Geschoss prallt ab | **Mirrorblade**: ein Spiegelbild wiederholt den letzten Schlag der Combo mit halber Kraft. **Prism Bow**: ein voll gespannter Schuss trifft zwei weitere Gegner | **Hand Mirror**: ein Treffer mit einem anderen Element als dem letzten gibt 10 Fokus, höchstens alle 2 Sekunden |
| Clockwork Caves | **Clockwork**: du baust 20 % schneller ab | **Second Hand** (Speer): jeder zwölfte Treffer macht dreifachen Schaden. **Clockbow**: der erste Schuss in den 3 Sekunden nach dem Ausweichen ist sofort voll gespannt | **Pocket Hour**: Skills sind 8 % schneller wieder bereit |
| Aurora Shelf | **Aurora**: jedes zehnte Geschoss eines Monsters fliegt zurück | **Aurora Staff**: die Geschosse wechseln im Flug ihr Element. **Valkyr Lance**: ein schwerer Stich friert ein, der nächste Treffer lässt das Eis zerspringen | **Northern Tiara**: Eis aus deinen Skills hält 2 Sekunden länger. Dazu der Schild **Runeblock**: wer ihn trifft, wird langsamer |
| Saffron Mesas | **Saffron**: je weniger Leben du hast, desto weniger Schaden nimmst du, bis zu 20 % | **Dervish Sword**: die Combo endet in einer Drehung, die alle um dich herum trifft. **Vulture Bow**: 20 % mehr Schaden an Gegnern unter halbem Leben | **Gilded Coin**: Dörfer zahlen 15 % mehr Smaragde |
| Giant's Garden | **Garden**: Blocken kostet 20 % weniger Haltung | **Needle Spear**: ein Stich geht durch und trifft zwei weitere Gegner in der Reihe. **Tyrant Sword**: ein Sieg gibt 8 Sekunden lang 15 % mehr Schaden | **Giant's Thimble**: 4 Herzen mehr |
| Cloudstep Peaks | **Cloudstep**: Wall Run hält 2 Sekunden länger | **Nimbus Pole**: wächst beim schweren Stich und reicht 3 Blöcke weiter. **Skybow**: je weiter der Schuss, desto mehr Schaden, bis zu 40 % ab 40 Blöcken | **Summit Medal**: 10 % mehr Schaden an Gegnern, die tiefer stehen |
| Abyss Gardens | **Abyssal**: du kannst unter Wasser atmen | **Coral Saber**: der letzte Schlag der Combo vergiftet. **Bridal Staff**: die Geschosse kreisen erst um dich und fliegen dann mit 15 % mehr Schaden dorthin, wo du hinsiehst | **Abyss Lure**: Alphas erscheinen in deiner Nähe mehr als doppelt so oft |
| Serpent Mangroves | **Serpent**: wer dich beißt oder schlägt, wird vergiftet | **Gaze Staff**: jeder fünfte Treffer auf einen Gegner versteinert ihn für 2 Sekunden, Bosse werden nur langsamer. **Viper Spear**: Treffer vergiften, jeder weitere verstärkt das Gift, bis zu fünfmal | **Coil Bracelet**: dein Gift heilt dich um 2 % seines Schadens |
| Sunken Library | **Archivist**: Skills machen 10 % mehr Schaden | **Quillbow**: die Pfeile bleiben stecken und explodieren nach einer Sekunde. **Tome Staff**: ein schweres Geschoss wiederholt den letzten Angriffs-Skill mit halber Kraft, höchstens alle 6 Sekunden. Dazu der Schild **Volume Shield**: jedes abgefangene Geschoss gibt 5 Fokus | **Royal Seal**: 5 % mehr Schaden an Bossen |
| Ember Orchard | **Orchard**: Feuer und Lava schaden dir nicht | **Harvest Sword**: ein Sieg macht den Skill bereit, der am längsten warten müsste. **Phoenix Bow**: die Pfeile fliegen brennend zu dir zurück und treffen alle auf dem Weg | **Ember Seal**: 12 % mehr Schaden mit Feuer-Skills |
| Bloodrose Thicket | **Bloodrose**: ein Sieg heilt 3 % deines Lebens | **Bloodrose Blade**: der letzte Schlag der Combo lässt bluten, und Wunden bluten doppelt so lange. **Briar Spear**: unter Getroffenen wachsen Dornen, die verletzen und verlangsamen. Dazu der Schild **Rosewindow Shield**: ein perfekter Block heilt 3 % deines Lebens | **Rose Signet**: Treffer gegen blutende Gegner geben doppelt Fokus |
| Twilight Reach | **Twilight**: beim Ausweichen kommst du durch Gegner hindurch und verlangsamst sie | **Duskbow**: ein Pfeil, der neben einem Gegner im Boden landet, trifft seinen Schatten und damit auch ihn. **Sunset Staff**: tagsüber Feuer, nachts neutral mit 20 % mehr Schaden | **Twilight Thread**: der erste Skill nach Blink kostet keinen Fokus |
| Frostglass Spires | **Frostglass**: wer 2 Sekunden stillsteht, bekommt einen Eisschild, der den nächsten Treffer halbiert, höchstens alle 8 Sekunden | **Frostglass Spear**: ein schwerer Stich lässt eine Reihe Eiszacken wachsen. **Hussar Sabre**: 25 % mehr Schaden aus dem Sprint | **Royal Snowflake**: Gegner ohne Haltung frieren ein und brauchen 1,5 Sekunden länger |
| Soulwillow Valley | **Soulwillow**: 6 Sekunden nach einem Sieg zählt jede Heilung doppelt | **Ferry Staff**: besiegte Gegner kämpfen 8 Sekunden lang als Geister für dich, höchstens drei zugleich. **Willowbow**: Treffer heilen dich um 1 % und Mitspieler und Haustiere in der Nähe um 5 % | **Spirit Bell**: Execution wirkt schon unter 30 % Leben |
| Silent Deep | **Silent**: deine Schritte machen kein Geräusch | **Hushblade**: der erste Treffer auf einen Gegner macht dreifachen Schaden, wenn du schleichst. **Null Staff**: getroffene Monsters können 3 Sekunden lang keine Fähigkeiten einsetzen | **Quiet Collar**: Smoke Bomb versteckt dich 3 Sekunden länger |
| Thunder Steps | **Thunderstep**: in der Luft kannst du zweimal hintereinander ausweichen | **Thunderspear**: ein schwerer Stich aus der Luft macht doppelten Schaden. **Stormstring Bow**: Treffer springen auf drei weitere Gegner über. **Basalt Buckler** (Schild): ein perfekter Block ruft einen Blitz auf den Angreifer | **Cloud Feather**: jedes Gleiten steigt am Anfang auf |
| Shattered Moor | **Shattered**: der erste Treffer alle 20 Sekunden geht daneben | **Riftsword**: ein schwerer Hieb trifft nach einer Sekunde noch einmal. **Gravity Staff**: Geschosse ziehen Gegner am Einschlag zusammen | **Gravity Bead**: schwere Treffer ziehen Gegner zusammen |
| Starfall Crater | **Starfall**: wer aus der Welt fällt, steht wieder auf festem Boden, höchstens alle 5 Minuten | **Comet Spear**: ein schwerer Stich macht je nach Entfernung bis zu 60 % mehr Schaden. **Zodiac Bow**: fünf Treffer verbinden sich zu einem Sternbild, das alle darin trifft | **Orbit Ring**: zwei Sterne kreisen um dich und treffen Gegner |
| Worldroot | **Worldroot**: tagsüber heilst du langsam | **Worldleaf Blade**: Ausweichen im letzten Moment schlägt zurück. **Oracle Staff**: die Geschosse fliegen dorthin, wo ein Gegner gleich sein wird | **Heartwood Sigil**: du kannst 25 Fokus mehr ansammeln |
| Tempest Crown | **Tempest**: Blitze können dich nicht betäuben | **Tempest Katana**: jeder dritte Treffer ruft einen Blitz. **Cyclone Spear**: ein schwerer Stich lässt 3 Sekunden lang einen Wirbelwind stehen. Dazu der Schild **Mastwall** (Tower Shield): aus dem Sprint gehoben rammt er Gegner weg | **Maelstrom Band**: jedes Ausweichen trifft alle Gegner um dich herum |

In den Ribbon Rivers fliegen Flüsse in Bögen durch die Luft. Man kann in ihnen hinaufschwimmen.

- Jede Art hat ein eigenes Teil. Selten ist es **makellos** (Pristine): Das braucht die Forge, um Ausrüstung dieses Bioms ab +6 zu verstärken.
- Die **Recipe Scroll** eines Bioms lehrt alle seine Rezepte. Monsters dort lassen sie selten fallen, ihr Alpha viel öfter. Man kann die Rezepte auch im Buch für 2 Punkte lernen.
- Neue Rezepte brauchen **ganze Stapel**: Alle Teile einer Zutat liegen in einem Feld. Das Rezeptbuch legt sie von selbst richtig hin.
- Die **Alpha Trail** verkauft der Hunter im Dorf für 6 Smaragde. In einem neuen Biom führt sie zum Alpha, sonst zeigt sie den Weg zum nächsten neuen Biom.

## Dörfer

In jedem normalen Dorf steht in der Mitte ein eigener Platz, und an den Straßen stehen sieben eigene Gebäude. Es gibt sie in fünf Fassungen: Ebene, Wüste, Savanne, Taiga und Schnee. Im Dorf ist das Level nie höher als 10.

| Gebäude | Was man dort tut |
|---|---|
| Village Square | Brunnen und **Quest Board** mit drei Aufgaben pro Tag: Monsters eines Elements besiegen, Materialien bringen, feindliche Mobs besiegen. Lohn: XP, Smaragde und Essenz, ab Level 15 für alle drei ein Memory Shard |
| Reinforcing Smithy | Reinforcing Forge für alle |
| Hunter's Lodge | tauscht 5 Teile von Monsters gegen 1 Smaragd |
| Essence Trader | tauscht 3 Essenzen gegen 1 eines anderen Elements |
| Training Yard | drei Puppen zeigen Schaden, Schaden pro Sekunde und Haltung. Der Trainer setzt für 20 Essenzen alle Skillpunkte zurück |
| Healing House | heilt vollständig, danach 5 Minuten Pause |
| Watchtower | zwei Wächter gegen Monster und angreifende Monsters |
| Map House | verkauft für 8 Smaragde eine Karte zur nächsten Arena, die zum eigenen Level passt |

Zum Ausprobieren: `/locate structure minecraft:village_plains` und in einem **neuen** Gebiet hingehen. Dörfer in schon besuchten Gegenden bleiben, wie sie sind.

## Die drei Städte

Jede Welt hat drei große Städte, etwa 1.500 Blöcke vom Spawn, in drei Richtungen verteilt. Die **City Map** der Gilde zeigt alle drei.

| Stadt | Land | Nur hier |
|---|---|---|
| **Cairnhold** | Zitadelle im Berg, Ringmauer, Aquädukt | Meisterschmied, Rüstungsfärber, Hall of the Forge |
| **Thornwall** | Terrassen am Felshang, Wachtürme | Pfeilmacher und Fallensteller, Arena of Trials, Hall of the Hunt |
| **Bellmere** | Fachwerk im Tal, Glockenturm | Bibliothek, Markt mit sechs Ständen, Hall of Records |

- Überall gibt es Laden, Bäckerei, Gasthaus (Bett für 2 Smaragde), Essenztausch 2 gegen 1, Bank (27 Plätze, in allen Städten derselbe Inhalt) und Karawanen (3 Smaragde).
- **Shulkerkisten:** Der Laden (General Store) jeder Stadt verkauft sie unter Shulker Boxes, normal und in allen 16 Farben, für 20 Smaragde und ohne Limit.
- **Monster-Beute verkaufen:** Die Hunter Guild kauft unter Monster Loot auch, was nur eine Monsterart hinterlässt, in jeder Lodge und in den Städten: 5 Teile, 3 Biom-Materialien oder 1 Pristine-Teil auf einmal. Teile und Materialien bringen 1 Smaragd, ab Biom-Level 17 zwei, ab 31 drei; Pristine-Teile das Doppelte. Jede Sorte bis zu 12-mal am Tag.
- **Baublöcke in Bellmere:** Jeder der sechs Marktstände verkauft unter Wood, Stone, Colors, Wool und Glass 119 Sorten, immer 16 Stück für 1 Smaragd und ohne Limit.
- In den Mauern erscheinen keine Monster, und die Blöcke der Stadt lassen sich nicht abbauen. Du kannst aber überall eigene Blöcke setzen, benutzen und wieder abbauen. Nur TNT, Kolben, Schwämme, Eimer und Feuer gehen dort nicht.
- **Sicher:** Innerhalb der Mauern können Monster dich nicht verletzen und verlieren dich als Ziel, die Wachen kümmern sich um sie. Nach fünf ruhigen Sekunden heilen Wunden langsam. Wer ein Verbrechen offen hat, verliert den Schutz, und der Kampf in der Arena of Trials bleibt echt.
- **Leben:** Bürger reden miteinander, kaufen ein und grüßen, Kinder laufen durch die Straßen, ein Barde spielt die Melodie der Stadt, und Katzen, Hunde und Hühner lassen sich streicheln. Morgens, mittags und abends läutet die Glocke, abends trifft man sich beim Barden und im Gasthaus.
- **Verbrechen:** Wer einen Bürger direkt schlägt, wird von den Wachen gejagt, und die Läden schließen. Strafe beim Hauptmann am Tor: 10 Smaragde nach einem Schlag, 40 nach einem Mord. Ein Schlag ist auch nach 20 Minuten außerhalb der Stadt vergessen. Flächenskills treffen keine Bürger.

### Ränge und Aufträge der Gilde

| Rang | Ruhm | Level | Prüfung | Bringt |
|---|---|---|---|---|
| Novice | 0 | – | – | 1 Auftrag |
| Tracker | 50 | 10 | einen Alpha allein besiegen | 2 Aufträge, 5 % Rabatt |
| Hunter | 150 | 20 | ein großes Kultlager räumen | Alpha-Aufträge, Jagdhorn |
| Veteran | 350 | 32 | einen Boss auf Zeit besiegen | 3 Aufträge, 10 % Rabatt, Boss-Aufträge |
| Master | 700 | 45 | drei Bosse hintereinander | Statue, Titel, goldener Umhang |

An jeder Tafel hängen sechs Aufträge, jeden Tag neue. Etwa jeder zehnte ist ein Kopfgeld mit doppeltem Ruhm.

### Dörfer wachsen

Erfüllte Aufträge für ein Dorf lassen es über Nacht wachsen. Gebaut wird nur auf freien Plätzen, nie über etwas, das ein Spieler gesetzt hat.

- **Market Village** (5 Aufträge): Karawanenhalt, Taverne mit einem Gerücht pro Tag, ein Laden aus seiner Stadt, zwei Wachen mehr.
- **Protected Town** (15 Aufträge): Mauer mit Tor, Wachhaus, Garten, zweite Tafel, ein Haus für 60 Smaragde.
- **Überfälle:** Ab Level 15 kann nachts der Kult angreifen, höchstens alle fünf Nächte und nur mit einem Spieler in der Nähe. Es kommen drei Wellen. Gerettet: ein Auftrag zählt und alles ist einen Tag 20 % billiger. Verloren: die Läden schließen einen Tag, niemand stirbt.

## Bosse

Jeder Boss steht schon in seiner Arena, still wie eine Statue. Er erwacht, sobald du die Kampffläche betrittst oder ihn triffst. Das gilt für die Bosse der seltenen Biome, der Geschichte und des Nethers. Man muss nichts herstellen und nichts opfern.

- Nach einem Sieg kommt ein Boss der Biome oder des Nethers zurück, sobald alle seine Arena verlassen haben, einer der Geschichte nach drei Tagen.
- Die Rezepte für Sigils gibt es nicht mehr. Wer ein Paket davon gekauft hatte, bekommt die Punkte zurück. Ein altes Sigil holt einen besiegten Boss vor der Zeit zurück.
- Auf Friedlich steht kein Boss in den Arenen.

- Leuchtende Flächen aus Ender-Partikeln zeigen, wo gleich etwas einschlägt. Eine zweite Linie läuft auf den Rand zu. Kommt sie an, schlägt es ein.
- Wenn ein Boss erwacht, erscheint sein Name groß zwischen zwei Linien, mit eigenem Spruch, eigenen Farben und seinem Siegel. Die Lebensleiste kommt gleich danach.
- Angriffe mit roter Markierung lassen sich nicht blocken.
- Jeder leuchtende Ring, der über den Boden nach außen läuft, macht Schaden. Mit einem Sprung im richtigen Moment kommt man darüber.
- Betäubt nehmen Bosse 1,5-fachen Schaden. Jeder weitere Spieler zählt wie 50 % mehr Leben.
- Sind 10 Sekunden lang alle Spieler tot oder fort, verschwindet der Boss und steht gleich wieder still in der Mitte, mit vollem Leben.
- Die Arena geht zu Bruch und setzt sich wieder zusammen, sobald der Boss das nächste Mal erwacht. Mit `/gamerule minecraft:mob_griefing false` bleibt der Boden ganz.

**Gulgrath** (Level 5, 235 Leben) ist eine Riesenkröte mit einem Schrein auf dem Rücken. Er zieht mit der Zunge, springt mit einer Welle auf den Bauch und spuckt Schlamm. Ab halbem Leben taucht er in den Boden und springt unter dir hoch.

| Boss | Was er tut | Ab halbem Leben |
|---|---|---|
| **Vespergong**, Riesenfledermaus (Level 10) | drei Schallringe zum Überspringen, Sturzflug, zwei Flügelhiebe | **Screech**: vier große Ringe, die von den Säulen zurückkommen |
| **Cindrak**, Schlackenechse (15) | Feueratem, Schwanzdrehung, Lavaregen mit Pfützen, Sprung nach vorn | **Meltdown**: die Kruste platzt, danach ist er schneller, nimmt aber mehr Schaden |
| **Mycelia**, Pilzmutter (20) | Sporenwolken, Wurzeln in einer Linie, ruft Pilzkinder, Schlag mit dem Hut | **Bloom**: ihre Kinder heilen sie, also zuerst die Kinder besiegen |
| **Prismara**, Kristallspinne (25) | Netze, sechs Stiche, Splitterfächer mit Lücken, Sprung | **Mirrors**: Licht springt zwischen fünf Spiegeln |
| **Ossuron**, Knochenriese (30) | Keule, Rundumschlag, Stampfen, wirft Knochen | **Heart**: die Brust öffnet sich, mit jedem Schlag bricht der Boden nah oder fern |
| **Karkathel**, Tempelkrabbe (35) | Schere, Wasserstrahl, rollt hinterher, Blasen. Der Tempel schützt von hinten | verliert das Haus, wird klein und sehr schnell |
| **Hrimgard**, Eismammut (40) | Sturmlauf, Frostatem, Stoßzähne, Elfenbeinsplitter, Stampfen | **Blizzard**: nur hinter einer Säule ist man sicher |
| **Nihilex**, das Auge der Leere (45) | Blick, vier Hände von oben, Sog mit Schlag nah und dann fern | tauscht deinen Platz mit seinem Schatten, **Eclipse** verdunkelt die Arena |

Nach dem großen Angriff ist jeder von ihnen erschöpft und nimmt mehr Schaden. Dieser Moment ist die beste Gelegenheit.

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

## Welche Monsters wo leben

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
| Whisperfield | Pufflet, Gossipeep, Hushhare, Loamling, Windmother |
| Lanternwood | Wickwing, Barkmask, Glimmerimp, Mossknight, Lampbearer |
| Candlefen | Waxwalker, Fenlure, Drownbell, Reedwitch, Wickfather |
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

- **Modelle:** Die Monsters sind Quader-Modelle aus `tools/pal_models.py`, nicht aus Blender. BlendLib ist noch nicht eingebaut. Die Verbindung steckt nur in `PalRenderers`, dort lassen sich Blender-Modelle später einsetzen.
- **Zusätzliche Pakete:** „Everyday Crafting“ (Level 5) enthält alle übrigen Minecraft-Rezepte.
- **Reihenfolge:** Umgesetzt ist jetzt der Umbauplan mit allen 40 neuen Biomen.
- **Neue Biome:** Eigene Weltgenerierung statt der Bibliothek Biolith, damit die Arena immer genau in der Biommitte liegt.

## Werte ändern

Alles liegt als JSON unter `src/main/resources/data/crystalbound/`: `pal_species`, `recipe_packs`, `biome_danger` und `recipe`.

Die Dateien der Monsters erzeugt `tools/pals.py`. Dort stehen Werte, Fähigkeiten und Biome aller Arten an einer Stelle, die Modelle in `tools/pal_models.py`.
Farben, Pflanzen und Landmarken der seltenen Biome stehen in `tools/biomes.py`, Boden und Arenen in `RareBiome.java`.
Die Klänge der Drachen berechnet `tools/make_sounds.py` (braucht numpy und ffmpeg), samt `sounds.json`, Untertiteln und `ModSounds.java`.
Alles über die neuen Biome steht in `tools/realms.py`, die Modelle ihrer Monsters in `tools/realm_models.py`.
Rüstung, Waffen und Relikte der Bosse stehen in `tools/gear.py`, die Forge in `tools/forge.py`, die Skills in `tools/skills.py`.
Rucksäcke und Wegpunkte stehen in `tools/packs.py` (`python3 tools/packs.py preview` malt die fünf Modelle).
Nach einer Änderung das Skript laufen lassen und neu bauen. Direkt geänderte Dateien überschreibt es.

## Bauen

Braucht Java 25.

```
./gradlew build                # fertige Datei: build/libs/crystalbound-1.0.19.jar
./gradlew test                 # Formeln und Daten
./gradlew runClientGameTest    # spielt die Kernpunkte in einem echten Client durch
python3 tools/make_textures.py # Texturen neu zeichnen
python3 tools/biomes.py        # Dateien der seltenen Biome und Arenen neu erzeugen
python3 tools/make_sounds.py   # Klänge der Drachen neu berechnen
python3 tools/pals.py         # alle Dateien der Monsters neu erzeugen
```
