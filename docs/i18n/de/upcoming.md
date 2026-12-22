# Kommende Neuerungen

> **Noch nicht veröffentlicht.** Alles auf dieser Seite ist in der Entwicklung fertig, aber **noch nicht in der Version auf CurseForge (0.7.0-beta)**. Es kommt mit **0.9.0-beta**, dem letzten großen Schritt vor 1.0, und Details können sich bis dahin noch ändern.

## Gemeinsam spielen {#multiplayer}

### Spectrobes tauschen {#trading}

Zwei Spieler im Umkreis von 8 Blöcken können über ihre Prizmods Spectrobes tauschen. Wähle **Tauschen**, such einen Spieler in der Nähe aus und sende eine Anfrage; der andere antwortet in seinem eigenen Prizmod. Jede Seite bietet ein Spectrobe aus dem Lager an und prüft Art, Variante, Stufe, Werte, Qualität und Herkunft des anderen. Beide wählen **Bereit** und dann **Tausch bestätigen**. Eine geänderte Auswahl hebt die Bestätigungen auf.

Weggehen, das Prizmod schließen, sterben oder die Verbindung trennen bricht den Tausch ab, ohne dass jemand etwas verliert. Nach einem erfolgreichen Tausch fliegen zwei Energiespuren zwischen den Spielern. Neue Erweckungen speichern, wer sie erweckt hat, und diese Herkunft wandert mit dem Spectrobe.

### Geschützte Ausgrabungstische {#excavation-tables}

Wer einen Ausgrabungstisch zuerst öffnet, reserviert ihn. Sind weitere Spieler online, wähle vor der Arbeit **Privat** oder **Teilen (+3)**: Beim Teilen können bis zu drei weitere Spieler im Umkreis von 8 Blöcken helfen. Jeder Fund gehört dem Spieler, der ihn eingelegt hat; nur er kann ihn entnehmen, das Ergebnis freilegen und einsammeln, auch nach einem Neustart. Weder Trichter noch das Abbauen des Tisches umgehen das.

Auch die geteilte Anrechnung ist fairer: Nur wer wirklich am Fund gearbeitet hat und beim Freilegen in der Nähe ist, erhält Fortschritt. Der Besitzer bekommt die normalen Erfahrungspunkte, Helfer die Hälfte.

### Reservierte Inkubatoren {#incubators}

Wer einen Inkubator öffnet, reserviert ihn. Andere Spieler können ihn während der Nutzung weder öffnen noch abbauen, und Trichter können keine Gegenstände mehr in Inkubatoren oder Ausgrabungstische legen oder daraus entnehmen.

### Mehrspieler-Fortschritte {#advancements}

Ein neuer Zweig, **Gemeinsam stärker**, erscheint, sobald zwei Spieler gleichzeitig online sind, im LAN oder auf einem Server, und bleibt für diese Welt freigeschaltet. Er hat fünf Ziele: gemeinsam ausgraben, gemeinsam ein Fossil mit perfekter Medaille bergen, einen Tausch abschließen, einen Vortex-Überfall mit mindestens zwei Spielern gewinnen und alle davon erreichen. Siehe [Fortschritte](advancements.md).

## Deine Begleiter {#companions}

### Artenindex {#species-index}

Eine neue Schaltfläche **Index** im Prizmod listet alle Arten nach Nummer. Arten, die du besessen hast, zeigen ihr Porträt und ihre drei Farben, die sich füllen, sobald du sie findest; der Rest erscheint als **???**-Silhouette. Ein getauschtes Spectrobe behält seinen Eintrag, und bestehende Welten füllen den Index mit den Spectrobes, die du schon besitzt.

### Neun weitere Arten mit eigenem Design {#designs}

**Fünfzehn Arten** haben jetzt eigenes Modell, eigene Textur und Animationen, statt bisher sechs: Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda und Masetto. Siehe [Spectrobe-Liste](spectrobes.md) und [Designgalerie](gallery.md).

### Lebendigere Childs {#child-life}

Mit aktiviertem lebendigem Begleiterverhalten können sich zwei ruhende Childs in der Nähe ihrer Besitzer nähern und ein paar Sekunden begrüßen; danach warten sie 30–50 Sekunden bis zur nächsten Begegnung. Beim Folgen machen sie außerdem kleine, sichere Umwege. Nichts davon verändert Werte oder unterbricht Scannen, Füttern oder Folgen. Jede Art hat jetzt ihr eigenes Temperament, Reaktionstempo, ihren eigenen Ruf und ihre eigene Art, Mineralien zu tragen.

## Erkundung {#exploration}

### Scanner-Aufladung {#scanner}

Nach einem Scan lädt der Scanner **8 Sekunden** lang auf. Die Zeit ist persönlich: Child- oder Dimensionswechsel setzen sie nicht zurück. Das HUD zeigt **Scan [Taste]**, wenn er bereit ist, die verbleibenden Sekunden während der Aufladung und **Beschäftigt**, wenn dein Begleiter gerade nicht scannen kann, etwa weil er ein Mineral trägt. Serverbetreiber können 0 bis 60 Sekunden über `scanCooldownSeconds` einstellen. Die Scanringe laufen außerdem flüssiger und sind günstiger zu zeichnen.

### Sicheres Zuhause, ruhigere Tage {#vortices}

Solange Spectrobes nicht kämpfen können, halten sich Krawl-Vortexe von deinem Zuhause fern: Im Umkreis von **48 Blöcken** um dein Bett oder deinen Seelenanker erscheint kein natürlicher Vortex, und ein Vortex verfolgt dich nicht, solange du in diesem Bereich bist. Tagsüber werden Vortexe nur halb so oft gefunden; nachts und bei Gewitter bleibt alles gleich. Beides lässt sich mit `safeRadius` und `dayDiscoveryMultiplier` anpassen. Siehe [Vortexe](vortices.md).

### Mineralerze baut man wie Stein ab {#ores}

Mineralerze brauchen jetzt so lange wie das Gestein um sie herum: Stein-Erze wie Stein, Tiefenschiefer-Erze wie Tiefenschiefer. Partikel und Farben bleiben gleich.

## Optionale Mods {#integrations}

- **JEI:** Seiten dazu, was jeder Rohfund am Ausgrabungstisch freilegen kann, welche Art jedes Fossil erweckt und wie man Mineralien und Prizmods benutzt.
- **Jade:** Beim Blick auf einen Inkubator siehst du Fossil, Erweckungsfortschritt, Signal und Farbe; beim Blick auf ein Spectrobe Stadium, Element und Besitzer sowie Stufe und KP, wenn der Besitzer online ist.

Beide sind optional; Spectrobes Reforged funktioniert auch ohne sie.

## Leistung und Fehlerbehebungen {#fixes}

- Ausgrabungstische und das Prizmod senden nur noch Änderungen statt des ganzen Zustands, was volle Server entlastet.
- Leichteres Zeichnen von Begleitern, Krawl, HUD und Scanringen.
- Krawl behalten nach dem Neuladen einer Welt Art, Größe und Gesundheit.
- Verwaiste Vortexe einer entladenen Begegnung räumen sich selbst auf.
- Weniger wiederholte Tauschanfrage-Meldungen und strengere Grenzen für wiederholte Fütterungsanfragen.
- Der Ausgräber-Dorfbewohner hat ein neues Aussehen.
- Dieses Wiki hat ein neues Design.

## Vor dem Update {#updating}

Deine Welten und Spectrobes bleiben erhalten. Da sich das Netzwerkprotokoll ändert, **müssen Server und alle Spieler dieselbe neue Version nutzen**: Ein aktualisierter Client kann keinem alten Server beitreten und umgekehrt.
