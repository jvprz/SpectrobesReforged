# Einstellungen und Server

Persönliche Einstellungen ändern nur dein eigenes Spiel. Welt- und Servereinstellungen bestimmen das Spielgeschehen für alle.

!!! glance "Wo du sie findest"
    - **Im Spiel** Esc → Spectrobes
    - **Modliste** Mods → Spectrobes Reforged → Konfiguration
    - **Deine Datei** `config/spectrobesreforged-client.toml`
    - **Weltdatei** `<world>/serverconfig/spectrobesreforged-server.toml`

## Persönliche Einstellungen

| Einstellung | Standard | Wirkung |
| --- | --- | --- |
| Wirbelpartikel | Hoch | Partikeldichte der Wirbel |
| Effektlautstärke | 100% | Lautstärke der Effekte, des Scanners, der Erweckung und der Krawl-Geräusche des Mods |
| Scanner-Lautstärke | 100% | Nur Scanner-Geräusche |
| Scanner-Signale | Bild und Ton | Signale anzeigen, Töne abspielen oder beides |
| Ausgrabungserklärungen | An | Längere Werkzeugbeschreibungen im Ausgrabungstisch |
| Weniger Oberflächenbewegung | Aus | Weniger bewegte Dekoration im Ausgrabungstisch und im Prizmod |
| Medaillen neben Spectrobe-Namen anzeigen | An | Medaillenabzeichen neben Spectrobe-Namen anzeigen |
| Erweckungseingabe | Spielgeräusche | Steuert den Inkubator mit Spielgeräuschen oder deinem Mikrofon, mit Optionen für Gerät und Empfindlichkeit |

## Begleiter-HUD

Öffne **Esc → Spectrobes → HUD anpassen**. Ziehe die Vorschau, um sie zu verschieben, scrolle oder nutze − / +, um die Größe zu ändern (50–150%, Standard 100%), wähle die Ecke (standardmäßig unten links; in den unteren Ecken steht das Kind über dem Team, in den oberen darunter) oder setze alles zurück. Neben der Schnellleiste rückt es über Herzen und Hungerleiste, wenn es sie verdecken würde. Diese Einstellungen werden auf deinem Computer gespeichert.

## Servereinstellungen {#server-settings}

Im Einzelspielermodus ist deine Welt ihr eigener Server. Auf einem dedizierten Server bearbeitest du die Datei der Welt und startest neu.

| Einstellung | Standard | Wirkung |
| --- | --- | --- |
| Natürliche Wirbel | An | Wirbel erscheinen von selbst. Beschworene Wirbel funktionieren immer. |
| Suchintervall | 60 s | Zeit zwischen den Suchprüfungen |
| Versuchswahrscheinlichkeit | 0.5 | Chance, dass eine Prüfung versucht, einen Wirbel zu platzieren |
| Persönliche Pause | 5 Min. | Ruhezeit, nachdem du einen Wirbel gefunden oder einen Überfall beendet hast |
| Wirbelgeschwindigkeit | 3,5 Blöcke/s | Wie schnell Wirbel verfolgen |
| Geladene Wirbel pro Dimension | 32 | Höchstzahl geladener Wirbel pro Dimension |
| `safeRadius` | 48 | Keine Wirbel innerhalb dieser Entfernung zu einem Wiedereinstiegspunkt. 0 schaltet es aus. |
| `dayDiscoveryMultiplier` | 0.5 | Entdeckungschance am Tag. 1 belässt sie wie in der Nacht. |
| `scanCooldownSeconds` | 8 | Aufladezeit des Scanners, 0–60 Sekunden |
| `livingCompanions` | An | Begleiterleben: Begrüßungen, Umwege und Reaktionen |
| `fetchMinerals` | An | Begleiter heben Mineralien in der Nähe auf und bringen sie dir |
| `mineralPatienceSeconds` | 30 | Wie lange ein Begleiter wartet, bevor er ein getragenes Mineral frisst |
| `vortexDimensions` | `minecraft:overworld` | Dimensionen, in denen Wirbel von selbst erscheinen. Beschworene Wirbel funktionieren überall. |
| `vortexBiomeBlacklist` | Leer | Biom-IDs oder -Tags (`#…`), in denen nie von selbst Wirbel erscheinen. Beschworene Wirbel sind nicht betroffen. |
| `logTrades` | An | Eine Zeile im Serverlog für jeden abgeschlossenen Prizmod-Tausch |

### Kampf {#battle-settings}

Diese Werte stimmen die [Kämpfe](vortices.md#battles) gegen Krawl ab.

| Einstellung | Standard | Wirkung |
| --- | --- | --- |
| `typeAdvantage` | 1.5 | Schaden gegen die unterlegene Eigenschaft |
| `typeDisadvantage` | 0.67 | Schaden gegen die überlegene Eigenschaft |
| `krawlPower` | 0.6 | Wie stark Krawl Spectrobes im Vergleich zu Spielern treffen |
| `spectrobePower` | 2.4 | Stärke des Grundangriffs eines Spectrobes |
| `restBetweenMovesTicks` | 30 | Ticks, die ein Team-Spectrobe nach jedem Angriff wartet (20 Ticks = 1 s) |
| `abilityChargePerHit` | 12 | Ladung (von 100), die jeder deiner Treffer bei einem Krawl hinzufügt |
| `abilityChargePerSpeedPoint` | 3 | Zusätzliche Ladung pro Treffer für jeden Punkt Ladegeschwindigkeit |

## Mehrspieler

- Der Server und alle Spieler müssen **dieselbe Mod-Version** verwenden, mit Minecraft 1.21.1, NeoForge, GeckoLib und Java 21.
- Installiere **Curios** auf beiden Seiten, wenn du den Prizmod-Slot möchtest.
- Der Server prüft jede Prizmod-Aktion, jeden Tausch, jede Fütterung und jeden Scan, sodass Spieler nicht auf die Spectrobes anderer zugreifen können.
- Art- und Krawl-Daten werden beim Beitreten und nach `/reload` synchronisiert.
- Der Server legt automatisch [Prizmod-Sicherungen](commands.md#prizmod-backups) jedes Spielers an, die Operatoren wiederherstellen können.
