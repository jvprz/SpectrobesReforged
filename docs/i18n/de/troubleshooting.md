# Problemlösung

Schnelle Antworten auf die häufigsten Probleme. Wenn deines nicht dabei ist, [melde es](#report-an-issue).

## Das Spiel startet nicht

Prüfe Minecraft **1.21.1**, ein aktuelles **NeoForge**, **Java 21** und die **NeoForge-1.21.1**-Version von **GeckoLib**. Entferne doppelte Versionen des Mods und teste eine saubere Instanz, bevor du einem anderen Mod die Schuld gibst.

## Ich kann keinem Server beitreten

Der Server und dein Spiel müssen genau dieselbe Version von Spectrobes Reforged verwenden.

## Der Inkubator hat keinen Strom

Er braucht ein Redstone-Signal an einer der beiden Hälften, keinen Brennstoff und keine Energiekabel. Beide Hälften müssen intakt und der Bereich geladen sein. Siehe [Erwecken](awakening.md#if-it-does-not-work).

## Mein Begleiter fehlt

!!! steps ""
    1. Öffne den Prizmod und prüfe, ob ein Jungtier im Begleiterplatz ist.
    2. Warte ein paar Sekunden: Ein fehlender Begleiter wird automatisch zurückgeholt.
    3. Verschiebe ihn ins Lager und wieder zurück, um ihn zu aktualisieren.

Benutze nicht `/spectrobes give`, um ihn zurückzuholen: Das erstellt stattdessen einen neuen Eintrag.

## Der Scanner tut nichts

Prüfe, ob **R** auf **Scannen** und nicht auf einen anderen Mod gelegt ist, ob dein Begleiter draußen ist und ob du in seiner Nähe bist. Vielleicht lädt er auch noch auf: Das HUD zeigt die verbleibenden Sekunden. Siehe [Scannen](fossils.md#scanning).

## Ein Mineral wirkt nicht

Es muss an deinem eigenen Begleiter benutzt werden. Seine Werte sind vielleicht schon am Maximum der Art oder das Level ist bereits erreicht. Diamant hat noch keine Wirkung.

## „Bereit zur Entwicklung“, aber nichts passiert

Entwicklung ist noch nicht spielbar. Der angezeigte Fortschritt vergleicht nur Mineralien, Level und Kämpfe mit den künftigen Anforderungen.

## Ein Problem melden {#report-an-issue}

Schreibe in **#bug-reports** auf [Discord](https://discord.gg/zCSxWk4CtJ) oder eröffne ein [GitHub-Issue](https://github.com/jvprz/SpectrobesReforged/issues) mit:

- Versionen von Mod, Minecraft, NeoForge und GeckoLib.
- Einzelspieler oder Server sowie alle anderen Mods oder Datenpakete.
- Den genauen Schritten, was du erwartet hast und was passiert ist.
- Screenshots und dem relevanten Teil von `latest.log` oder dem Absturzbericht.

!!! warning "Bevor du ein Log teilst"
    Entferne persönliche Daten, Serveradressen, Tokens und Webhook-URLs.
