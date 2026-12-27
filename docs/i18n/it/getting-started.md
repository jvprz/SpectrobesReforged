# Primi passi

Dall’installazione al tuo primo compagno già nella prima sessione di gioco: bastano materiali di inizio partita, un geode e un fossile.

!!! glance "In breve"
    - **Minecraft** 1.21.1 con NeoForge 21.1.219 o successivo
    - **Richiesti** GeckoLib 4.8.3+ e Java 21
    - **Facoltativi** Curios (slot extra), JEI e Jade
    - **Primo obiettivo** Crea un Prizmod e un’incubatrice, poi risveglia un fossile

## Installazione

!!! steps ""
    1. Crea un’istanza di Minecraft **1.21.1** con **NeoForge**.
    2. Scarica Spectrobes Reforged da [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
    3. Installa **GeckoLib** per NeoForge 1.21.1. La maggior parte dei launcher propone di aggiungerlo automaticamente.
    4. Se installi a mano, metti entrambi i file JAR nella cartella `mods` dell’istanza.
    5. Avvia il gioco e crea un mondo.

!!! warning "Prima di aggiornare"
    Tieni una sola versione di Spectrobes Reforged nella cartella `mods` e fai un backup dei mondi prima di aggiornare. Su un server, il server e tutti i giocatori devono usare la stessa versione.

## Crea l’equipaggiamento

Per giocare ti servono tre blocchi e oggetti. Il ricettario li sblocca man mano che avanzi, ma puoi sempre crearli a mano.

### Prizmod

Il tuo dispositivo per la collezione. Apre il deposito dei tuoi Spectrobe, lo slot del compagno e la squadra, e serve per scambiare, consultare l’indice e dare minerali.

{{PRIZMOD_RECIPE}}

Combina un Prizmod con un colorante qualsiasi per ricolorarlo. La collezione appartiene a te, non all’oggetto: ricolorare o perdere un Prizmod non cancella mai i tuoi Spectrobe.

### Tavolo di scavo

I fossili grezzi vanno puliti qui prima di poter essere risvegliati. Vedi [Scava](excavation.md).

{{EXCAVATION_RECIPE}}

### Incubatrice

Riporta in vita un fossile pulito. Si fabbrica con materiali di inizio partita (vetro, frammenti di ametista da un geode, redstone, ferro e rame) e per funzionare richiede un segnale redstone.

{{INCUBATOR_RECIPE}}

## Il tuo primo compagno

!!! steps ""
    1. Scava un minerale fossile con un piccone di ferro o migliore. Più avanti il tuo compagno potrà [scansionarli](fossils.md#scanning); per il primo, cerca sottoterra in un qualsiasi [bioma dei fossili](fossils.md#where-to-look).
    2. Pulisci il fossile grezzo al **tavolo di scavo** finché non raggiunge almeno il 90%, poi estrailo.
    3. Piazza l’**incubatrice** con uno spazio libero alla sua sinistra e alimentala con redstone, per esempio con una leva.
    4. Inserisci il fossile pulito, premi **Avvia** e mantienila alimentata per circa 10 secondi.
    5. Apri il tuo **Prizmod**: il nuovo Spectrobe è nello slot del compagno e compare accanto a te.

!!! tip "Prove in Creativa"
    `/give @s spectrobesreforged:komainu_fossil` dà un fossile pulito che puoi mettere direttamente nell’incubatrice.

## Comandi

| Tasto | Azione |
| --- | --- |
| **R** | Il tuo compagno scansiona il terreno |
| **G** | Apre il tuo Prizmod (equipaggiato o trasportato) |
| **Esc → Spectrobes** | Disposizione dell’HUD, preferenze e feedback |

Riassegna entrambi i tasti in **Opzioni → Comandi → Associazione tasti → Spectrobes Reforged**. Non fanno nulla mentre scrivi in chat o se è aperta un’altra schermata.

## Mod facoltativi {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) aggiunge uno slot **Prizmod** che non occupa l’inventario. Senza Curios, tieni il Prizmod nell’inventario o nella mano secondaria. In multigiocatore, installalo sul server e su ogni client.
- **JEI** mostra cosa può rivelare ogni reperto grezzo, in quale specie si risveglia ogni fossile e come funzionano minerali e Prizmod.
- **Jade** mostra il fossile, il progresso e il colore dentro un’incubatrice, e lo stadio, l’elemento e il proprietario di uno Spectrobe.

Spectrobes Reforged funziona completamente anche senza nessuno di essi.

{{ITEM_CREDITS}}
