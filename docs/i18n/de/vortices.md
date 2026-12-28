# Wirbel

Schwarz-violette Krawl-Wirbel streifen über die Oberfläche. Berühre einen, und ein Überfall beginnt: Besiege jede Welle, um Mineralien und EP zu verdienen.

!!! glance "Auf einen Blick"
    - **Wo** Im Freien in der Oberwelt, nie in der Nähe deines Betts
    - **Verfolgung** Erkennt dich auf 40 Blöcke, bewegt sich mit 3,5 Blöcken/s und gibt nach 30 s auf
    - **Überfall** Drei Krawl pro Spieler, bis zu 16 Spieler
    - **Belohnung** Wertemineralien und EP für jeden Teilnehmer

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Wie Wirbel erscheinen {#discovery-in-survival}

Solange du im Freien bist, prüft das Spiel alle **60 Sekunden** mit **50 % Chance**, ob es einen Wirbel **26–36 Blöcke** entfernt auf freiem natürlichem Boden platziert. Nachts ist das etwa ein Wirbel alle 6–8 Minuten. Eine Prüfung garantiert keinen Wirbel: Gelände, andere Spieler und nahe Wirbel können ihn verhindern.

- Erfordert die Schwierigkeit Leicht, Normal oder Schwer und aktiviertes `doMobSpawning`.
- Nicht, solange du unter der Erde oder unter einem Dach bist, im Kreativ- oder Zuschauermodus.
- Nachdem du einen gefunden oder einen Überfall beendet hast, hast du **5 Minuten Ruhe**.
- Wenn du eine Minute lang nichts gedrückt hast (AFK), erscheint für dich kein neuer Wirbel.
- Ein unbenutzter Wirbel verschwindet nach 20 Minuten.

## Sicheres Zuhause und ruhige Tage {#safe-home}

Bis Spectrobes kämpfen können, halten sich Wirbel von deinem Zuhause fern:

- **Sicheres Zuhause:** Innerhalb von **48 Blöcken** um deinen Wiedereinstiegspunkt (Bett oder Seelenanker) erscheint kein Wirbel, und bis 128 Blöcke nur **halb so viele**. Ein verfolgender Wirbel gibt auf, solange du im 48-Block-Bereich bist.
- **Ruhige Tage:** Tagsüber werden Wirbel **nur halb so oft** gefunden. Nachts und bei Gewitter gilt die volle Chance.
- **Lagerfeuer:** Ein brennendes Lagerfeuer im Umkreis von **32 Blöcken** macht Wirbel **75 % seltener**. Mehrere addieren sich nicht, gelöschte zählen nicht.
- **Seelenlagerfeuer:** Ein brennendes Seelenlagerfeuer im Umkreis von **32 Blöcken** bewirkt das Gegenteil: Wirbel sind **dreimal so wahrscheinlich**, tagsüber wie nachts, und deine Pause nach einem Wirbel schrumpft auf ein Drittel. Ein Lagerfeuer und ein Seelenlagerfeuer zusammen heben sich auf.
- **Höhlen:** Unter der Erde oder unter einem Dach erscheinen für dich nie Wirbel, und ein verfolgender Wirbel gibt auf, wenn du dort ankommst.

## Krawl nach Biom {#krawl-by-biome}

Das Biom, in dem ein Wirbel erscheint, legt seine Eigenschaft fest. Jede Welle stammt aus einer zufälligen Krawl-Familie, und ihr Anführer hat diese Eigenschaft.

| Klima | Anführer | Beispiele |
| --- | --- | --- |
| Heiß | Corona · Blovant, Swar, Swarmec | Wüste, Savanne, Tafelberge, Dschungel |
| Gemäßigt | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Ebenen, Wälder, Sümpfe |
| Kalt | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Verschneite Biome, Taigas, vereiste Gipfel |

Biome außerhalb der Fossilbiom-Listen richten sich nach ihrer Temperatur: **1,0 oder wärmer → Corona**, **unter 0,2 → Flash**, sonst Aurora. Das gilt auch für Biome aus Mods.

{{BIOMES}}

## Die Verfolgung

Ein Wirbel folgt dir mit etwa **3,5 Blöcken pro Sekunde**: Im Sprint hängst du ihn ab. Er warnt dich, wenn er erscheint und wenn er die Verfolgung beginnt. Er überwindet einblockige Stufen, Stufen und Treppen, aber hohe Mauern, Wasser und Klippen können ihn aufhalten. Bist du mehr als **48 Blöcke** entfernt, verliert er dich, und nach **30 Sekunden** Verfolgung gibt er auf und löst sich auf. Pfeile prallen an einem ruhenden Wirbel ab.

## Überfälle {#encounter-rules}

Wenn du einen Wirbel berührst, beginnt ein Überfall mit einer Leiste, die die verbleibenden Krawl anzeigt.

- Jeder lebende Spieler im Umkreis von **32 Blöcken** nimmt teil und fügt **drei Krawl** hinzu, bis zu 16 Spieler und 48 Krawl.
- Die Krawl tauchen **5–6 Blöcke** entfernt in einer Wolke aus Wirbelgas auf und halten ihre Angriffe **3 Sekunden** lang zurück, damit du dich bereit machen kannst.
- Besiege **jeden Krawl aus jeder Welle**, um zu gewinnen. Krawl lassen selbst nichts fallen; die Belohnungen gibt es am Ende.
- Allein beendet dein Tod den Überfall ohne Belohnung. In einer Gruppe geht er weiter, solange noch jemand lebt, aber deine Todesstrafe bleibt bestehen.
- Dein Jungtier wartet während des Überfalls sicher verstaut und kommt danach zurück.
- Mit anderen Spielern zeigt das HUD die Spectrobes, die deine Verbündeten im Überfall draußen haben, mit einer Lebensleiste.
- Bleibt **20 Sekunden** lang kein Spieler des Überfalls in der Nähe oder dauert er **10 Minuten**, wird er abgebrochen, auch wenn du weit weggehst.
- Ein Sieg heilt dein Team und belebt besiegte Mitglieder wieder. Ein abgebrochener oder verlorener Überfall nicht.

| Spieler | C-Mineralien je Spieler | B-Mineralien je Spieler | EP je Spieler |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Die Mineralien sind zufällig Kraft, Verteidigung oder Gesundheit. Jeder Tod entfernt deine B-Mineralien und ein C-Mineral (mindestens eines bleibt) und teilt deine EP. Ein Überfall ohne Tode kann außerdem A- oder A+-Futter oder einen Samen (10%) geben. Spieler, die am Ende offline sind, erhalten ihre Belohnung, wenn sie das nächste Mal online sind.

## Schnelltest {#quick-test}

Führe auf offenem Boden mit Leicht, Normal oder Schwer diesen Befehl aus und wechsle in den Überlebensmodus:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Serverbetreiber können Entdeckung, Geschwindigkeit, sicheren Radius und Häufigkeit am Tag in den [Servereinstellungen](settings.md#server-settings) ändern.
