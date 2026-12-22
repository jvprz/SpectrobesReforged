# Prossime novità

> **Non ancora pubblicato.** Tutto ciò che trovi in questa pagina è completo in sviluppo ma **non è nella versione su CurseForge (0.7.0-beta)**. Arriverà con la **0.9.0-beta**, l’ultimo grande passo prima della 1.0, e alcuni dettagli possono ancora cambiare.

## Giocare insieme {#multiplayer}

### Scambiare Spectrobe {#trading}

Due giocatori entro 8 blocchi possono scambiarsi Spectrobe dai loro Prizmod. Scegli **Scambia**, seleziona un giocatore vicino e invia una richiesta; l’altro risponde dal proprio Prizmod. Ognuno offre uno Spectrobe dal deposito e controlla specie, variante, livello, statistiche, qualità e origine dell’altro. Entrambi scelgono **Pronto** e poi **Conferma scambio**. Cambiare un’offerta annulla le conferme.

Allontanarsi, chiudere il Prizmod, morire o disconnettersi annulla lo scambio senza perdite. Uno scambio riuscito fa viaggiare due scie di energia tra i giocatori. I nuovi risvegli registrano chi li ha risvegliati e questa origine segue lo Spectrobe.

### Tavoli da scavo protetti {#excavation-tables}

Il primo giocatore che apre un tavolo da scavo lo riserva. Con altri giocatori online, scegli **Privato** o **Condividi (+3)** prima di lavorare: condividere permette a un massimo di altri tre giocatori entro 8 blocchi di aiutare. Ogni reperto appartiene a chi lo ha inserito; solo quella persona può toglierlo, estrarre il risultato e raccoglierlo, anche dopo un riavvio. Né le tramogge né rompere il tavolo permettono di aggirarlo.

Anche il merito condiviso è più giusto: progredisce solo chi ha davvero lavorato sul reperto ed è vicino al momento dell’estrazione. Il proprietario riceve l’esperienza normale, gli aiutanti la metà.

### Incubatrici riservate {#incubators}

Aprire un’incubatrice la riserva. Un altro giocatore non può aprirla né romperla mentre è in uso, e le tramogge non possono più inserire o togliere oggetti da incubatrici e tavoli da scavo.

### Progressi multigiocatore {#advancements}

Un nuovo ramo, **Meglio insieme**, compare quando due giocatori sono online contemporaneamente, in LAN o su server, e resta sbloccato per quel mondo. Ha cinque obiettivi: scavare insieme, recuperare insieme un fossile con medaglia perfetta, completare uno scambio, vincere un’incursione di vortice con due o più giocatori e ottenerli tutti. Vedi i [progressi](advancements.md).

## I tuoi compagni {#companions}

### Indice delle specie {#species-index}

Un nuovo pulsante **Indice** nel Prizmod elenca tutte le specie in ordine di numero. Quelle che hai posseduto mostrano ritratto e tre colori, che si riempiono man mano che li trovi; le altre appaiono come sagome **???**. Scambiare uno Spectrobe ne conserva la voce, e i mondi esistenti riempiono l’indice con gli Spectrobe che possiedi già.

### Nove specie in più con un design proprio {#designs}

**Quindici specie** hanno ora modello, texture e animazioni proprie, contro le sei precedenti: Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda e Masetto. Vedi l’[elenco degli Spectrobe](spectrobes.md) e la [galleria](gallery.md).

### Child più vivaci {#child-life}

Con il comportamento da compagno vivo attivo, due Child a riposo vicino ai loro proprietari possono avvicinarsi e salutarsi per qualche secondo, poi aspettano 30–50 secondi prima di un altro incontro. Mentre ti seguono fanno anche piccole deviazioni sicure. Niente di tutto ciò cambia le statistiche o interrompe scansione, nutrimento o inseguimento. Ogni specie ha ora il suo temperamento, la sua velocità di reazione, il suo verso e il suo modo di trasportare i minerali.

## Esplorazione {#exploration}

### Ricarica dello scanner {#scanner}

Dopo una scansione lo scanner si ricarica per **8 secondi**. Il tempo è personale: cambiare Child o dimensione non lo azzera. L’HUD mostra **Scan [tasto]** quando è pronto, i secondi mancanti durante la ricarica e **Occupato** quando il compagno non può scansionare, per esempio se trasporta un minerale. Chi gestisce il server può impostarlo da 0 a 60 secondi con `scanCooldownSeconds`. Gli anelli della scansione sono anche più fluidi e meno costosi da disegnare.

### Casa sicura e giornate più tranquille {#vortices}

Finché gli Spectrobe non possono combattere, i vortici Krawl stanno lontani da casa tua: nessun vortice naturale compare entro **48 blocchi** dal tuo letto o ancora della rinascita, e un vortice smette di inseguirti finché sei in quella zona. Di giorno i vortici si trovano la metà delle volte; di notte e durante i temporali nulla cambia. Entrambe le cose si regolano con `safeRadius` e `dayDiscoveryMultiplier`. Vedi i [vortici](vortices.md).

### I minerali si estraggono come la pietra {#ores}

I minerali ora richiedono lo stesso tempo della roccia che li circonda: quelli in pietra come la pietra, quelli in ardesia profonda come l’ardesia profonda. Particelle e colori restano uguali.

## Mod opzionali {#integrations}

- **JEI:** pagine con ciò che ogni reperto grezzo può rivelare al tavolo da scavo, la specie risvegliata da ogni fossile e come usare minerali e Prizmod.
- **Jade:** guardando un’incubatrice vedi fossile, progresso del risveglio, segnale e colore; guardando uno Spectrobe vedi stadio, elemento e proprietario, oltre a livello e PS se il proprietario è online.

Entrambe sono opzionali; Spectrobes Reforged funziona anche senza.

## Prestazioni e correzioni {#fixes}

- Tavoli da scavo e Prizmod inviano solo ciò che cambia invece dell’intero stato, alleggerendo i server affollati.
- Disegno più leggero di compagni, Krawl, HUD e anelli di scansione.
- I Krawl mantengono specie, dimensione e salute dopo aver ricaricato un mondo.
- I vortici orfani di un incontro scaricato si rimuovono da soli.
- Meno messaggi ripetuti di richiesta di scambio e limiti più severi alle richieste di nutrimento ripetute.
- Il villico scavatore ha un nuovo aspetto.
- Questa wiki ha un nuovo design.

## Prima di aggiornare {#updating}

I tuoi mondi e i tuoi Spectrobe vengono conservati. Poiché cambia il protocollo di rete, **il server e tutti i giocatori devono usare la stessa nuova versione**: un client aggiornato non può entrare in un server vecchio e viceversa.
