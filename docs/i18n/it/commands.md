# Comandi

Tutto si trova sotto `/spectrobes`. `info` funziona per ogni giocatore; il resto richiede i permessi da operatore o i trucchi attivi. Eseguili come giocatore, non dalla console del server.

## Rapporto del compagno

```text
/spectrobes info
```

Mostra il tuo compagno (specie, colore, livello, statistiche e id), la dimensione della squadra e le versioni di mod, Minecraft e NeoForge. **Clicca sulla prima riga per copiarlo** e incollalo in una segnalazione di bug.

## Dare uno Spectrobe

```text
/spectrobes give <species> [color]
```

Aggiunge al tuo **deposito** una voce di livello 1 con statistiche base. Il colore è 0, 1 o 2 (predefinito 0). Spostala nello slot del compagno nel Prizmod per usarla. Viene registrata nell’indice del Prizmod, quindi conta per i progressi di collezione.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Curare gli Spectrobe equipaggiati

```text
/spectrobes heal
```

Ripristina tutti i PS allo slot del compagno e ai sei slot della squadra. Il deposito non viene modificato.

## Trovare rovine e crateri

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Mostra le rovine antiche o il cratere di meteorite più vicini entro circa 1600 blocchi. Clicca sulle coordinate per compilare un comando di teletrasporto. `/locate` non li trova perché non sono strutture. Se quel terreno non è ancora stato generato, il risultato è una previsione: il sito compare solo se il suolo è abbastanza piano e asciutto.

## Vortici

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` crea un vortice sei blocchi davanti a te; aggiungi `blovant` (Corona), `viblova` (Aurora) o `blova` (Flash) per sceglierne il Krawl, altrimenti usa quello del bioma. `clear` rimuove tutti i vortici entro 64 blocchi, o nel raggio indicato; un’incursione in corso viene annullata.

`/givespectrobe` e `/spectrobehealth` funzionano ancora come scorciatoie.

## Comandi vanilla utili

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` costruisce il sito nel punto in cui ti trovi: usalo su terreno pianeggiante e asciutto in un bioma dei fossili.
