# Erste Schritte

Von der frischen Installation zu deinem ersten Begleiter schon in deiner ersten Spielsitzung: Du brauchst nur frühe Materialien, eine Geode und ein Fossil.

!!! glance "Auf einen Blick"
    - **Minecraft** 1.21.1 mit NeoForge 21.1.219 oder neuer
    - **Erforderlich** GeckoLib 4.8.3+ und Java 21
    - **Optional** Curios (zusätzlicher Slot), JEI und Jade
    - **Erstes Ziel** Stelle einen Prizmod und einen Inkubator her und erwecke dann ein Fossil

## Installation

!!! steps ""
    1. Erstelle eine Minecraft-**1.21.1**-Instanz mit **NeoForge**.
    2. Lade Spectrobes Reforged von [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged) herunter.
    3. Installiere **GeckoLib** für NeoForge 1.21.1. Die meisten Launcher bieten an, es automatisch hinzuzufügen.
    4. Wenn du von Hand installierst, lege beide JAR-Dateien in den `mods`-Ordner der Instanz.
    5. Starte das Spiel und erstelle eine Welt.

!!! warning "Vor dem Update"
    Behalte nur eine Version von Spectrobes Reforged im `mods`-Ordner und sichere deine Welten vor jedem Update. Auf einem Server müssen der Server und alle Spieler dieselbe Version verwenden.

## Ausrüstung herstellen

Zum Spielen brauchst du drei Blöcke und Gegenstände. Das Rezeptbuch schaltet sie nach und nach frei, du kannst sie aber jederzeit von Hand herstellen.

### Prizmod

Dein Sammelgerät. Er öffnet dein Spectrobe-Lager, den Begleiterplatz und dein Team, und mit ihm tauschst du, siehst den Index ein und verfütterst Mineralien.

{{PRIZMOD_RECIPE}}

Kombiniere einen Prizmod mit einem beliebigen Farbstoff, um ihn umzufärben. Deine Sammlung gehört dir, nicht dem Gegenstand: Umfärben oder Verlieren eines Prizmods löscht deine Spectrobes nie.

### Ausgrabungstisch

Hier müssen rohe Fossilien gereinigt werden, bevor sie erweckt werden können. Siehe [Ausgraben](excavation.md).

{{EXCAVATION_RECIPE}}

### Inkubator

Erweckt ein sauberes Fossil zum Leben. Er wird aus frühen Materialien hergestellt (Glas, Amethystscherben aus einer Geode, Redstone, Eisen und Kupfer) und braucht zum Betrieb ein Redstone-Signal.

{{INCUBATOR_RECIPE}}

## Dein erster Begleiter

!!! steps ""
    1. Baue ein Fossilerz mit einer Eisenspitzhacke oder besser ab. Später kann dein Begleiter [danach scannen](fossils.md#scanning); für das erste suchst du unter der Erde in einem beliebigen [Fossilbiom](fossils.md#where-to-look).
    2. Reinige das rohe Fossil am **Ausgrabungstisch**, bis es mindestens 90 % erreicht, und berge es dann.
    3. Stelle den **Inkubator** mit einem freien Platz links davon auf und versorge ihn mit Redstone, zum Beispiel mit einem Hebel.
    4. Lege das saubere Fossil ein, drücke **Starten** und halte ihn etwa 10 Sekunden lang mit Strom versorgt.
    5. Öffne deinen **Prizmod**: Der neue Spectrobe ist im Begleiterplatz und erscheint neben dir.

!!! tip "Im Kreativmodus testen"
    `/give @s spectrobesreforged:komainu_fossil` gibt dir ein sauberes Fossil, das du direkt in den Inkubator legen kannst.

## Steuerung

| Taste | Aktion |
| --- | --- |
| **R** | Dein Begleiter scannt den Boden |
| **G** | Öffnet deinen Prizmod (ausgerüstet oder getragen) |
| **Esc → Spectrobes** | HUD-Anordnung, Einstellungen und Feedback |

Beide Tasten kannst du unter **Optionen → Steuerung → Tastenbelegung → Spectrobes Reforged** ändern. Sie tun nichts, während du im Chat schreibst oder ein anderer Bildschirm offen ist.

## Optionale Mods {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) fügt einen **Prizmod**-Slot hinzu, der keinen Inventarplatz belegt. Ohne Curios trägst du den Prizmod im Inventar oder in der Nebenhand. Im Mehrspielermodus installierst du es auf dem Server und auf allen Clients.
- **JEI** zeigt, was jede Rohprobe enthüllen kann, zu welcher Art jedes Fossil erwacht und wie Mineralien und Prizmods funktionieren.
- **Jade** zeigt Fossil, Fortschritt und Farbe in einem Inkubator sowie Stadium, Element und Besitzer eines Spectrobes.

Spectrobes Reforged funktioniert auch ganz ohne sie.

{{ITEM_CREDITS}}
