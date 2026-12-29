# Erwecken

Der Inkubator verwandelt ein sauberes Fossil in einen lebenden Spectrobe. Das Geräusch, das er ganz am Ende hört, entscheidet über die Farbe.

!!! glance "Auf einen Blick"
    - **Benötigt** Ein sauberes Fossil und ein Redstone-Signal
    - **Dauer** 200 Ticks, etwa 10 Sekunden
    - **Farbe** Bestimmt durch das Signal im letzten Tick
    - **Ergebnis** Ein neuer Spectrobe in deinem Begleiterplatz oder Lager

{{INCUBATOR_RECIPE}}

Kombiniere einen Inkubator mit einem beliebigen Farbstoff, um seine Farbe zu ändern.

{{INCUBATOR_DYE_RECIPES}}

{{SHOT_INCUBATOR}}

## Die Maschine aufbauen

!!! steps ""
    1. Stelle den Inkubator auf: Er belegt den Block, auf den du zielst, und den **links** daneben, oder den rechts, wenn links belegt ist, und darüber muss Platz frei bleiben. Ein Block, den du daraufsetzt, landet einen Block höher, wie auf einer Stufe. Knöpfe und Hebel kommen an die Seiten und die Rückseite.
    2. Versorge eine der beiden Hälften mit einem **Redstone-Signal**, zum Beispiel mit einem Hebel oder einer Redstone-Fackel.
    3. Benutze ihn, um seinen Bildschirm zu öffnen.

Er braucht weder Brennstoff noch Energiekabel: „Kein Strom“ heißt nur, dass er kein Redstone-Signal erhält.

## Ein Fossil erwecken

!!! steps ""
    1. Lege ein sauberes Fossil in den Slot und drücke **Starten**.
    2. Halte ihn mit Strom versorgt, während sich die Leiste füllt. Ohne Strom pausiert der Vorgang.
    3. Die letzten drei Sekunden werden 3–2–1 heruntergezählt.
    4. Das Fossil wird verbraucht, und der Spectrobe kommt in deinen **Begleiterplatz**, wenn dieser leer ist, sonst ins **Lager**.

Nur der Spieler, der gestartet hat, kann mit **Stoppen** abbrechen, und das Fossil geht nicht verloren. Wer den Inkubator öffnet, reserviert ihn: Solange er benutzt wird, kann niemand sonst ihn öffnen oder abbauen, selbst wenn du die Verbindung trennst.

Bist du beim Abschluss mehr als 16 Blöcke entfernt oder in einer anderen Dimension, sagt dir eine Chatnachricht, welcher Spectrobe erwacht ist und wo der Inkubator steht. Mit [Jade](getting-started.md#integrations) zeigt jede der beiden Hälften Fossil, Fortschritt und voraussichtliche Farbe.

## Die Farbe wählen {#color}

Der Inkubator lauscht auf Geräusche in der Nähe und wandelt sie in ein Signal von **0 bis 16** um. Nur der Wert im **letzten Tick** zählt.

{{DIAGRAM_COLORS}}

- **Stille** ergibt Variante 0, die Originalfarben. Für den Timer ist nie ein Geräusch nötig.
- Spielgeräusche in der Nähe (Schritte, Türen, Notenblöcke …) erzeugen kurze Spitzen.
- Ein **Plattenspieler**, der im Umkreis von 16 Blöcken spielt, liefert ein gleichmäßiges, wechselndes Signal, das vom Lied und von der Entfernung abhängt.
- Die Anzeige zeigt das aktuelle Signal, die erwartete Variante und ihre Quelle. Behalte sie während des Countdowns im Blick.

!!! tip "Nutze dein Mikrofon"
    Standardmäßig stammt das Signal von Spielgeräuschen. Unter **Esc → Spectrobes → Erweckungseinstellungen** kannst du die Eingabe auf dein **Mikrofon** umstellen, das Gerät wählen, seine Empfindlichkeit anpassen und es testen: Sprich für jede Farbe leise, normal oder laut. Der Ton bleibt auf deinem Computer; nur der Signalpegel wird gesendet.

Du kannst die Farbe eines Spectrobes später mit [Chroma](minerals.md#chroma) ändern.

## Wenn es nicht funktioniert {#if-it-does-not-work}

| Problem | Was du prüfen solltest |
| --- | --- |
| „Kein Strom“ | Ein Redstone-Signal muss eine der beiden Hälften erreichen. |
| Starten ist ausgegraut | Lege ein Fossil ein; vielleicht läuft bereits eine andere Erweckung. |
| Die Leiste ist voll, aber nichts kommt an | Der Spieler, der gestartet hat, muss online sein, und der Inkubator geladen und mit Strom versorgt. |
| Der Spectrobe erscheint nicht | Öffne den [Prizmod](prizmod.md) und prüfe den Begleiterplatz. |
