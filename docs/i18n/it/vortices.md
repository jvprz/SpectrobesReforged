# Vortici

Vortici Krawl neri e viola vagano in superficie. Toccane uno e inizia un’incursione: sconfiggi ogni ondata per guadagnare minerali e XP.

!!! glance "In breve"
    - **Dove** All’aperto nell’Overworld, mai vicino al tuo letto
    - **Inseguimento** Ti rileva a 40 blocchi, si muove a 3,5 blocchi/s e si arrende dopo 30 s
    - **Incursione** Tre Krawl per giocatore, fino a 16 giocatori
    - **Ricompensa** Minerali delle statistiche e XP per ogni partecipante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Come compaiono i vortici {#discovery-in-survival}

Mentre sei all’aperto, il gioco controlla ogni **60 secondi**, con il **50% di probabilità**, se piazzare un vortice a **26–36 blocchi** su terreno naturale sgombro. Di notte è circa un vortice ogni 6–8 minuti. Un controllo non garantisce un vortice: il terreno, altri giocatori e vortici vicini possono impedirlo.

- Richiede la difficoltà Facile, Normale o Difficile e `doMobSpawning` attivo.
- Non mentre sei sottoterra o sotto un tetto, in Creativa o da spettatore.
- Dopo averne trovato uno, o finito un’incursione, hai **5 minuti di calma**.
- Se non premi niente da un minuto (AFK), non ti compaiono nuovi vortici.
- Un vortice inattivo scompare dopo 20 minuti.

## Casa sicura e giornate tranquille {#safe-home}

Finché gli Spectrobe non potranno combattere, i vortici restano lontani da dove vivi:

- **Casa sicura:** nessun vortice compare entro **48 blocchi** dal tuo punto di rinascita (letto o ancora della rinascita), e solo **la metà** fino a 128 blocchi. Un vortice che ti insegue si arrende finché sei entro i 48 blocchi.
- **Giornate tranquille:** di giorno i vortici si trovano **la metà delle volte**. Le notti e i temporali mantengono la probabilità piena.
- **Falò:** un falò acceso entro **32 blocchi** rende i vortici **più rari del 75%**. Più falò non si sommano, e spenti non contano.
- **Falò delle anime:** un falò delle anime acceso entro **32 blocchi** fa il contrario: i vortici diventano **tre volte più probabili**, di giorno come di notte, e la tua pausa dopo un vortice si riduce a un terzo. Un falò normale e uno delle anime accesi insieme si annullano.
- **Grotte:** sottoterra o sotto un tetto non ti compaiono mai vortici, e uno che ti insegue si arrende quando ci arrivi.

## Krawl per bioma {#krawl-by-biome}

Il bioma in cui compare un vortice ne stabilisce la proprietà. Ogni ondata è di una famiglia di Krawl scelta a caso, e il suo capo ha quella proprietà.

| Clima | Capo | Esempi |
| --- | --- | --- |
| Caldo | Corona · Blovant, Swar, Swarmec | Deserto, savana, calanchi, giungle |
| Temperato | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Pianure, foreste, paludi |
| Freddo | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Biomi innevati, taighe, picchi ghiacciati |

I biomi che non sono negli elenchi dei biomi dei fossili usano la loro temperatura: **1.0 o più → Corona**, **sotto 0.2 → Flash**, altrimenti Aurora. Questo include i biomi aggiunti da altri mod.

{{BIOMES}}

## L’inseguimento

Un vortice ti segue a circa **3,5 blocchi al secondo**: correndo lo semini. Ti avvisa quando compare e quando inizia a inseguirti. Supera gradini di un blocco, lastre e scale, ma muri alti, acqua e scogliere possono fermarlo. Se ti allontani oltre **48 blocchi** ti perde, e dopo **30 secondi** di inseguimento si arrende e si dissolve. Le frecce rimbalzano su un vortice inattivo.

## Incursioni {#encounter-rules}

Toccare un vortice avvia un’incursione con una barra che mostra i Krawl rimasti.

- Ogni giocatore vivo entro **32 blocchi** si unisce e aggiunge **tre Krawl**, fino a 16 giocatori e 48 Krawl.
- I Krawl emergono a **5–6 blocchi** in una nube di gas del vortice e trattengono gli attacchi per **3 secondi**, per darti il tempo di prepararti.
- Sconfiggi **tutti i Krawl di tutte le ondate** per vincere. I Krawl non rilasciano nulla da soli; le ricompense vengono date alla fine.
- Da solo, morire termina l’incursione senza ricompense. In gruppo, continua finché qualcuno è vivo, ma la tua penalità per la morte resta.
- Il tuo Cucciolo aspetta al sicuro nel deposito durante l’incursione e torna dopo.
- Durante l’incursione, in alto sullo schermo compare un pannello viola per ogni Krawl ancora in piedi, con vita ed elemento; il capo di ogni ondata ha il nome in oro. Con più di sei Krawl la fila passa a caselle piccole e un «+N» conta quelli che non ci stanno.
- Finché partecipi, il cielo diventa nero e viola e una nebbia viola ti circonda. I giocatori fuori dall’incursione non la vedono.
- Con altri giocatori, l’HUD elenca gli Spectrobe che i tuoi alleati dell’incursione hanno fuori, con una barra della vita.
- Se nessun giocatore dell'incursione resta vicino per **20 secondi**, o dura **10 minuti**, l'incursione viene annullata, anche se ti allontani.
- La tua squadra non si riprende da sola. Usa una **capsula curativa** (ferro, vetro, rame e una fetta di anguria luccicante): salici sopra per 1 secondo con il Prizmod e uno Spectrobe ferito in squadra, e in 3 secondi cura tutta la squadra e rianima i membri esausti.

{{HEALING_POD_RECIPE}}

- I **sieri** curano uno Spectrobe: il base 50 PS, il deluxe 150, il super 250 e il totale tutta la salute. Il siero rianimante cura e rianima tutta la squadra. Clic destro per usarlo sullo Spectrobe che hai fuori, oppure **Cura** nel Prizmod. Vicino ai Krawl bisogna aspettare 5 secondi tra un siero e l'altro. Si impilano fino a 16.

{{SERUM_RECIPES}}

| Giocatori | Minerali C a testa | Minerali B a testa | XP a testa |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

I minerali sono Potenza, Difesa o Salute casuali. Ogni morte ti toglie i minerali B, un minerale C (lasciandone almeno uno) e divide la tua XP. Un’incursione senza morti può dare anche cibo A o A+ o un seme (10%). I giocatori offline alla fine ricevono la ricompensa la prossima volta che sono online.

## Battaglie {#battles}

Il tuo Spectrobe combatte da solo, ma si ferma dopo ogni mossa, quindi non può vincere un’incursione senza di te: devi combattere al suo fianco.

- **Capo** 35% più grande, 75% di vita e 25% di danno e Difesa in più, più difficile da spingere
- **Danno** Un colpo fa la potenza della mossa × l’Attacco di chi colpisce ÷ la Difesa del bersaglio × il vantaggio di proprietà, con una variazione fino al 10%. Vale in entrambi i sensi, tra il tuo Spectrobe e i Krawl.
- **Vita** Nel mondo uno Spectrobe ha come vita un quinto dei suoi PS. Il danno subito resta salvato nel Prizmod.
- **Le tue armi** Le armi di Minecraft sono neutre: fanno il loro danno normale e ignorano le proprietà.
- **Carica** Ogni colpo che dai a un Krawl mentre uno Spectrobe è fuori riempie la sua carica, di più se ha una velocità di carica alta. Con la carica piena, premi **R** per scatenare la sua abilità sul Krawl che guardi. L’HUD mostra la carica.

| Attaccante | Forte contro (×1,5) | Debole contro (×0,67) |
| --- | --- | --- |
| Corona | Aurora | Flash |
| Aurora | Flash | Corona |
| Flash | Corona | Aurora |

La stessa proprietà fa danno normale. Un colpo forte sprigiona scintille luminose, uno debole uno sbuffo di fumo.

## Prova rapida {#quick-test}

Su terreno aperto in Facile, Normale o Difficile, esegui questo comando e passa in Sopravvivenza:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Chi gestisce un server può modificare scoperta, velocità, raggio sicuro e frequenza diurna nelle [impostazioni del server](settings.md#server-settings).
