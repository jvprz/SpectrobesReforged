# Erkunden und scannen

Fossilien sind überall in der Oberwelt vergraben. Wo du gräbst, entscheidet über ihre Eigenschaft, wie tief, über ihre mögliche Seltenheit, und der Scanner deines Begleiters zeigt dir, wo du graben musst.

!!! glance "Auf einen Blick"
    - **Werkzeug** Eisenspitzhacke oder besser
    - **Corona** Heiße Biome
    - **Aurora** Gemäßigte Biome
    - **Flash** Kalte Biome
    - **Seltene Arten** Tiefer unter der Erde und in ihren Lieblingsbiomen
    - **Finden** Drücke **R**, um mit deinem Begleiter zu scannen

## Wo du suchen solltest {#where-to-look}

Jede Eigenschaft entsteht in ihrer eigenen Gruppe von Biomen. Abgebaute Fossilien lassen ein **rohes Fossil** fallen, das du am [Ausgrabungstisch](excavation.md) reinigst.

{{BIOMES}}

| Schicht | Wo | Pro Chunk |
| --- | --- | --- |
| Flache Taschen | 3–10 Blöcke unter der Oberfläche, nie freiliegend | 3 |
| Stein | Y 0 bis 72 | 3 |
| Tiefenschiefer | Y -64 bis -1 | 1 |

Das sind Versuche, keine Garantien: Der Boden muss geeignet sein. Neue Generierung erscheint nur in Chunks, die du noch nicht erkundet hast.

## Tiefe und Seltenheit {#rarity}

Die Art eines Fossils wird beim Abbauen festgelegt. Arten, die zur Entwicklung mehr Mineralien brauchen, sind **seltener**, und je tiefer das Fossil vergraben war, desto besser die Chance auf eine seltene.

{{DIAGRAM_DEPTH}}

| Seltenheit | Arten |
| --- | --- |
| Häufig | Aoi, Bartor, Danawa, Inkana, Kasumi, Kubaku, Mesa, Mossari, Nagu, Segu, Shakin, Spiko, Tenkro, Zoza |
| Ungewöhnlich | Gejio, Harumi, Komainu, Masetto, Samukabu |
| Selten | Dongor, Grilda, Vilar |

!!! tip "Jagd auf eine seltene Art"
    Nahe der Oberfläche taucht eine seltene Art etwa einmal unter hundert Fossilien auf; im Tiefenschiefer eher einmal unter siebzehn. Grabe tief in ihrem Lieblingsbiom, um die besten Chancen zu haben.

## Lieblingsbiome {#favorite-biomes}

Innerhalb ihrer Eigenschaft taucht jede Art in ihren Lieblingsbiomen **dreimal so oft** auf. Reise umher, um deinen Index zu vervollständigen.

{{FAVORITE_BIOMES}}

## Geologische Taschen {#environmental-raws}

Manche Biome verbergen außerdem kleine vergrabene Taschen aus ihrem eigenen Gestein, mit einem Fossil- oder Mineralerz in der Mitte. Sie liefern Rohstücke, die ihr Gelände im Ausgrabungstisch behalten.

| Tasche | Biome | Inhalt |
| --- | --- | --- |
| Blaueis | Verschneite und gefrorene Biome | Flash-Fossilien, Flashium-Mineralien |
| Sandstein | Wüste | Corona-Fossilien, Coronium-Mineralien |
| Roter Sandstein | Tafelberge | Corona-Fossilien, Coronium-Mineralien |
| Schlamm | Sumpf, Mangrovensumpf | Aurora-Fossilien, Aurorium-Mineralien |

{{ENVIRONMENTAL_ITEMS}}

## Ruinen und Krater {#fossil-sites}

{{SHOT_SITES}}

Zwei Arten von Fundorten versammeln Fossilien an einem Ort. Sie erscheinen nur auf recht ebenem, trockenem Boden in Fossilbiomen.

!!! note "Uralte Ruinen"
    Halb vergrabene Steinruinen mit vier zerbrochenen Säulen. Drei tragen noch die Symbole von Corona, Aurora und Flash. **Drei Blöcke unter dem mittleren Altar ist eine Truhe vergraben**, mit einem Fossil der örtlichen Eigenschaft, bei dem seltene Arten bevorzugt werden, sowie Mineralien. Im Boden ringsum sind weitere Fossilien versteckt.

!!! note "Meteoritenkrater"
    Eine seltene, verbrannte Mulde mit einem Kern aus Obsidian. Ihre Wände enthalten **Fossilien aller drei Eigenschaften** und gute Mineralerze. Am Rand liegen Wrackteile eines Schiffes neben einer halb vergrabenen Truhe.

## Scannen {#scanning}

{{SHOT_SCAN}}

Dein Jungtier-Begleiter kann vergrabene Fossilien und Mineralien spüren.

!!! steps ""
    1. Setze ein Jungtier in den Begleiterplatz des Prizmods und warte, bis es erscheint.
    2. Stell dich in seine Nähe und drücke **R**.
    3. Es bleibt stehen, sendet einen Ring aus und markiert, was es gefunden hat: **orange** für Fossilien, **hellblau** für Mineralien.

- Der Radius ist um deinen Begleiter zentriert und hängt von seiner Art ab: siehe die Spalte *Scanradius* in der [Spectrobe-Artenliste](spectrobes.md).
- Er sucht bis zu **64 Blöcke** in die Tiefe und markiert pro Scan höchstens **12 Erze**.
- Nach einem Scan **lädt dein Scanner 8 Sekunden lang auf**. Das HUD zeigt, wann er bereit ist.
- Fliegende Begleiter gleiten hinab und landen, bevor sie scannen.

!!! tip "Nichts gefunden?"
    Geh auf neuen Boden und scanne erneut: Das Erz kann außerhalb des Radius oder tiefer als 64 Blöcke liegen. Prüfe, ob der Begleiter draußen ist und **R** nicht mit etwas anderem belegt ist.
