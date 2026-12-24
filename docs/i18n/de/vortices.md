# Wirbel

Schwarz-violette Krawl-Wirbel streifen über die Oberfläche. Berühre einen, und ein Überfall beginnt: Besiege jede Welle, um Mineralien und EP zu verdienen.

!!! glance "Auf einen Blick"
    - **Wo** Im Freien in der Oberwelt, nie in der Nähe deines Betts
    - **Verfolgung** Erkennt dich auf 64 Blöcke, bewegt sich mit 5 Blöcken/s
    - **Überfall** Drei Krawl pro Spieler, bis zu 16 Spieler
    - **Belohnung** Wertemineralien und EP für jeden Teilnehmer

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Wie Wirbel erscheinen {#discovery-in-survival}

Solange du im Freien bist, prüft das Spiel alle **20 Sekunden** mit **50 % Chance**, ob es einen Wirbel **32–48 Blöcke** entfernt auf offenem, natürlichem Boden platzieren kann. Eine Prüfung ist kein garantierter Wirbel: Gelände, andere Spieler und Wirbel in der Nähe können ihn verhindern.

- Erfordert die Schwierigkeit Leicht, Normal oder Schwer und aktiviertes `doMobSpawning`.
- Nicht, während du unter der Erde, im Kreativ- oder im Zuschauermodus bist.
- Nachdem du einen gefunden oder einen Überfall beendet hast, hast du **60 ruhige Sekunden**.
- Ein unbenutzter Wirbel verschwindet nach 20 Minuten.

## Sicheres Zuhause und ruhige Tage {#safe-home}

Bis Spectrobes kämpfen können, halten sich Wirbel von deinem Zuhause fern:

- **Sicheres Zuhause:** Innerhalb von **48 Blöcken** um deinen Wiedereinstiegspunkt (Bett oder Seelenanker) erscheint kein Wirbel, und ein verfolgender Wirbel gibt auf, solange du in diesem Bereich bist.
- **Ruhige Tage:** Tagsüber werden Wirbel **nur halb so oft** gefunden. Nachts und bei Gewitter gilt die volle Chance.

## Krawl nach Biom {#krawl-by-biome}

Das Biom, in dem ein Wirbel erscheint, legt fest, welche Krawl er enthält, und zwar für jede Welle.

| Klima | Krawl | Beispiele |
| --- | --- | --- |
| Heiß | Blovant · Corona | Wüste, Savanne, Tafelberge, Dschungel |
| Gemäßigt | Viblova · Aurora | Ebenen, Wälder, Sümpfe |
| Kalt | Blova · Flash | Verschneite Biome, Taigas, vereiste Gipfel |

Biome außerhalb der Fossilbiom-Listen richten sich nach ihrer Temperatur: **1,0 oder wärmer → Corona**, **unter 0,2 → Flash**, sonst Aurora. Das gilt auch für Biome aus Mods.

{{BIOMES}}

## Die Verfolgung

Ein Wirbel folgt dir mit etwa **5 Blöcken pro Sekunde**: Gehen reicht nicht, Sprinten schon. Er erklimmt Absätze von einem Block, Stufen und Treppen, aber hohe Mauern, Wasser und Klippen können ihn aufhalten. Er verfolgt dich bis zu **80 Blöcke** weit, sofern niemand anderes näher ist. Pfeile prallen an einem unbenutzten Wirbel ab.

## Überfälle {#encounter-rules}

Wenn du einen Wirbel berührst, beginnt ein Überfall mit einer Leiste, die die verbleibenden Krawl anzeigt.

- Jeder lebende Spieler im Umkreis von **32 Blöcken** nimmt teil und fügt **drei Krawl** hinzu, bis zu 16 Spieler und 48 Krawl.
- Besiege **jeden Krawl aus jeder Welle**, um zu gewinnen. Krawl lassen selbst nichts fallen; die Belohnungen gibt es am Ende.
- Allein beendet dein Tod den Überfall ohne Belohnung. In einer Gruppe geht er weiter, solange noch jemand lebt, aber deine Todesstrafe bleibt bestehen.
- Dein Jungtier wartet während des Überfalls sicher verstaut und kommt danach zurück.

| Spieler | C-Mineralien je Spieler | B-Mineralien je Spieler | EP je Spieler |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Die Mineralien sind zufällig Kraft, Verteidigung oder Gesundheit. Jeder Tod entfernt deine B-Mineralien und ein C-Mineral (mindestens eines bleibt) und teilt deine EP. Ein Überfall ohne Tode kann außerdem A- oder A+-Futter, einen Samen (10%) oder ein Evolve M (1%) geben. Spieler, die am Ende offline sind, erhalten ihre Belohnung, wenn sie das nächste Mal online sind.

## Schnelltest {#quick-test}

Führe auf offenem Boden mit Leicht, Normal oder Schwer diesen Befehl aus und wechsle in den Überlebensmodus:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Serverbetreiber können Entdeckung, Geschwindigkeit, sicheren Radius und Häufigkeit am Tag in den [Servereinstellungen](settings.md#server-settings) ändern.
