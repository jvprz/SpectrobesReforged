# Risoluzione dei problemi

Risposte rapide ai problemi più comuni. Se il tuo non è qui, [segnalalo](#report-an-issue).

## Il gioco non si avvia

Verifica Minecraft **1.21.1**, un **NeoForge** recente, **Java 21** e la build **NeoForge 1.21.1** di **GeckoLib**. Rimuovi le versioni duplicate del mod e prova un’istanza pulita prima di dare la colpa a un altro mod.

## Non riesco a entrare in un server

Il server e il tuo gioco devono usare esattamente la stessa versione di Spectrobes Reforged.

## L’incubatrice non è alimentata

Le serve un segnale redstone su una delle due metà, non carburante né cavi di energia. Entrambe le metà devono essere intatte e la zona caricata. Vedi [Risveglia](awakening.md#if-it-does-not-work).

## Il mio compagno è sparito

!!! steps ""
    1. Apri il Prizmod e controlla che ci sia un Cucciolo nello slot del compagno.
    2. Aspetta qualche secondo: un compagno sparito viene riportato automaticamente.
    3. Spostalo nel deposito e poi di nuovo nello slot per aggiornarlo.

Non usare `/spectrobes give` per recuperarlo: crea invece una nuova voce.

## Lo scanner non fa nulla

Controlla che **R** sia assegnato a **Scansiona** e non a un altro mod, che il tuo compagno sia fuori e che tu gli sia vicino. Potrebbe anche essere ancora in ricarica: l’HUD mostra i secondi rimanenti. Vedi [scansione](fossils.md#scanning).

## Un minerale non ha effetto

Va usato sul tuo compagno. Le sue statistiche potrebbero essere già al massimo della specie, o il livello già raggiunto. Il diamante non ha ancora effetto.

## «Pronto per l’evoluzione» ma non succede nulla

L’evoluzione non è ancora giocabile. Il progresso mostrato confronta solo minerali, livello e battaglie con i requisiti futuri.

## Segnala un problema {#report-an-issue}

Scrivi in **#bug-reports** su [Discord](https://discord.gg/zCSxWk4CtJ) o apri una [segnalazione su GitHub](https://github.com/jvprz/SpectrobesReforged/issues) con:

- Versioni del mod, di Minecraft, NeoForge e GeckoLib.
- Giocatore singolo o server, e altri eventuali mod o datapack.
- I passaggi esatti, cosa ti aspettavi e cosa è successo.
- Screenshot e la parte rilevante di `latest.log` o del crash report.

!!! warning "Prima di condividere un log"
    Rimuovi informazioni personali, indirizzi di server, token e URL dei webhook.
