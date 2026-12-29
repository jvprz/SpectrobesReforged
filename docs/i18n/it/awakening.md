# Risveglia

L’incubatrice trasforma un fossile pulito in uno Spectrobe vivo. Il suono che sente proprio alla fine decide il colore.

!!! glance "In breve"
    - **Serve** Un fossile pulito e un segnale redstone
    - **Tempo** 200 tick, circa 10 secondi
    - **Colore** Deciso dal segnale nell’ultimo tick
    - **Risultato** Un nuovo Spectrobe nello slot del compagno o nel deposito

{{INCUBATOR_RECIPE}}

Combina un’incubatrice con qualsiasi colorante per cambiarne il colore.

{{INCUBATOR_DYE_RECIPES}}

{{SHOT_INCUBATOR}}

## Prepara la macchina

!!! steps ""
    1. Piazza l’incubatrice: occupa il blocco che guardi e quello alla sua **sinistra**, o alla sua destra se la sinistra è occupata, e ha bisogno di spazio libero sopra. Un blocco messo sopra va un blocco più in alto, come su una lastra. Pulsanti e leve vanno sui lati e sul retro.
    2. Dai a una delle due metà un **segnale redstone**, per esempio con una leva o una torcia di redstone.
    3. Usala per aprire la sua schermata.

Non servono carburante né cavi di energia: «non alimentata» significa solo che non riceve redstone.

## Risveglia un fossile

!!! steps ""
    1. Metti un fossile pulito nello slot e premi **Avvia**.
    2. Mantienila alimentata mentre la barra si riempie. Se perde l’alimentazione, si mette in pausa.
    3. Gli ultimi tre secondi vengono contati alla rovescia: 3–2–1.
    4. Il fossile viene consumato e lo Spectrobe va nello **slot del compagno** se è vuoto, altrimenti nel **deposito**.

Solo il giocatore che ha avviato può annullare con **Ferma**, e il fossile non va perso. Aprire l’incubatrice la riserva: nessun altro può aprirla o romperla mentre è in uso, anche se ti disconnetti.

Se sei a più di 16 blocchi o in un’altra dimensione quando finisce, un messaggio in chat ti dice quale Spectrobe si è risvegliato e dove si trova l’incubatrice. Con [Jade](getting-started.md#integrations), guardando una qualsiasi delle due metà vedi il fossile, il progresso e il colore previsto.

## Scegli il colore {#color}

L’incubatrice ascolta i suoni vicini e li trasforma in un segnale da **0 a 16**. Conta solo il valore nel **tick finale**.

{{DIAGRAM_COLORS}}

- Il **silenzio** dà la variante 0, i colori originali. Il suono non è mai necessario per il timer.
- I suoni di gioco vicini (passi, porte, blocchi sonori…) danno brevi picchi.
- Un **giradischi** in funzione entro 16 blocchi dà un segnale costante e variabile, che dipende dal brano e dalla distanza.
- L’indicatore mostra il segnale attuale, la variante prevista e la sua fonte. Tienilo d’occhio durante il conto alla rovescia.

!!! tip "Usa il microfono"
    Per impostazione predefinita il segnale proviene dai suoni del gioco. In **Esc → Spectrobes → Impostazioni del risveglio** puoi passare all’ingresso del **microfono**, scegliere il dispositivo, regolarne la sensibilità e provarlo: parla piano, normalmente o forte per ciascun colore. L’audio resta sul tuo computer; viene inviato solo il livello del segnale.

Puoi cambiare il colore di uno Spectrobe in seguito con [Chroma](minerals.md#chroma).

## Se non funziona {#if-it-does-not-work}

| Problema | Cosa controllare |
| --- | --- |
| «Non alimentata» | Un segnale redstone deve raggiungere una delle due metà. |
| Avvia è disattivato | Inserisci un fossile; potrebbe esserci già un risveglio in corso. |
| La barra è piena ma non arriva nulla | Il giocatore che ha avviato deve essere online, e l’incubatrice caricata e alimentata. |
| Lo Spectrobe non compare | Apri il [Prizmod](prizmod.md) e controlla lo slot del compagno. |
