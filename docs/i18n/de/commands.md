# Befehle

Alles liegt unter `/spectrobes`. `info` kann jeder Spieler nutzen; der Rest braucht Operatorrechte oder aktivierte Cheats. Führe sie als Spieler aus, nicht in der Serverkonsole.

## Begleiterbericht

```text
/spectrobes info
```

Zeigt deinen Begleiter (Art, Farbe, Stufe, Werte und ID), die Größe deines Teams und die Versionen von Mod, Minecraft und NeoForge. **Klicke auf die erste Zeile, um ihn zu kopieren**, und füge ihn in einen Fehlerbericht ein.

## Einen Spectrobe geben

```text
/spectrobes give <species> [color]
```

Fügt deinem **Lager** einen Eintrag der Stufe 1 mit Grundwerten hinzu. Die Farbe ist 0, 1 oder 2 (Standard 0). Verschiebe ihn im Prizmod in den Begleiterplatz, um ihn zu nutzen. Er wird im Prizmod-Index erfasst und zählt daher für die Sammelfortschritte.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Ausgerüstete Spectrobes heilen

```text
/spectrobes heal
```

Stellt die vollen LP im Begleiterplatz und in den sechs Teamplätzen wieder her. Das Lager ist nicht betroffen.

## Ruinen und Krater finden

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Zeigt die nächsten alten Ruinen oder den nächsten Meteoritenkrater im Umkreis von etwa 1600 Blöcken. Klicke auf die Koordinaten, um einen Teleportbefehl einzufügen. `/locate` findet sie nicht, weil sie keine Strukturen sind. Ist das Gelände noch nicht generiert, ist das Ergebnis eine Vorhersage: Der Fundort erscheint dort nur, wenn der Boden eben und trocken genug ist.

## Wirbel

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` erzeugt einen Wirbel sechs Blöcke vor dir; hänge `blovant` (Corona), `viblova` (Aurora) oder `blova` (Flash) an, um seinen Krawl zu wählen, sonst nimmt er den des Bioms. `clear` entfernt alle Wirbel im Umkreis von 64 Blöcken oder im angegebenen Radius; ein laufender Überfall wird abgebrochen.

`/givespectrobe` und `/spectrobehealth` funktionieren weiterhin als Abkürzungen.

## Nützliche Vanilla-Befehle

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` baut den Fundort dort, wo du stehst: Nutze es auf ebenem, trockenem Boden in einem Fossilbiom.
