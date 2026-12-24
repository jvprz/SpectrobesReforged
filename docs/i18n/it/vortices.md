# Vortici

Vortici Krawl neri e viola vagano in superficie. Toccane uno e inizia un’incursione: sconfiggi ogni ondata per guadagnare minerali e XP.

!!! glance "In breve"
    - **Dove** All’aperto nell’Overworld, mai vicino al tuo letto
    - **Inseguimento** Ti rileva a 64 blocchi, si muove a 5 blocchi/s
    - **Incursione** Tre Krawl per giocatore, fino a 16 giocatori
    - **Ricompensa** Minerali delle statistiche e XP per ogni partecipante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Come compaiono i vortici {#discovery-in-survival}

Mentre sei all’aperto, il gioco controlla ogni **20 secondi**, con il **50% di probabilità**, se tentare di piazzare un vortice a **32–48 blocchi** di distanza su terreno naturale aperto. Un controllo non garantisce un vortice: il terreno, altri giocatori e vortici vicini possono impedirlo.

- Richiede la difficoltà Facile, Normale o Difficile e `doMobSpawning` attivo.
- Non succede mentre sei sottoterra, in Creativa o in modalità spettatore.
- Dopo averne trovato uno, o finito un’incursione, hai **60 secondi di tranquillità**.
- Un vortice inattivo scompare dopo 20 minuti.

## Casa sicura e giornate tranquille {#safe-home}

Finché gli Spectrobe non potranno combattere, i vortici restano lontani da dove vivi:

- **Casa sicura:** nessun vortice compare entro **48 blocchi** dal tuo punto di rinascita (letto o ancora della rinascita), e un vortice che ti insegue rinuncia mentre sei in quella zona.
- **Giornate tranquille:** di giorno i vortici si trovano **la metà delle volte**. Le notti e i temporali mantengono la probabilità piena.

## Krawl per bioma {#krawl-by-biome}

Il bioma in cui compare un vortice stabilisce quali Krawl contiene, per tutte le ondate.

| Clima | Krawl | Esempi |
| --- | --- | --- |
| Caldo | Blovant · Corona | Deserto, savana, calanchi, giungle |
| Temperato | Viblova · Aurora | Pianure, foreste, paludi |
| Freddo | Blova · Flash | Biomi innevati, taighe, picchi ghiacciati |

I biomi che non sono negli elenchi dei biomi dei fossili usano la loro temperatura: **1.0 o più → Corona**, **sotto 0.2 → Flash**, altrimenti Aurora. Questo include i biomi aggiunti da altri mod.

{{BIOMES}}

## L’inseguimento

Un vortice ti segue a circa **5 blocchi al secondo**: camminare non basta, correre sì. Supera gradini di un blocco, lastre e scale, ma muri alti, acqua e scogliere possono fermarlo. Continua a inseguirti fino a **80 blocchi** di distanza se nessun altro è più vicino. Le frecce rimbalzano su un vortice inattivo.

## Incursioni {#encounter-rules}

Toccare un vortice avvia un’incursione con una barra che mostra i Krawl rimasti.

- Ogni giocatore vivo entro **32 blocchi** si unisce e aggiunge **tre Krawl**, fino a 16 giocatori e 48 Krawl.
- Sconfiggi **tutti i Krawl di tutte le ondate** per vincere. I Krawl non rilasciano nulla da soli; le ricompense vengono date alla fine.
- Da solo, morire termina l’incursione senza ricompense. In gruppo, continua finché qualcuno è vivo, ma la tua penalità per la morte resta.
- Il tuo Cucciolo aspetta al sicuro nel deposito durante l’incursione e torna dopo.

| Giocatori | Minerali C a testa | Minerali B a testa | XP a testa |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

I minerali sono Potenza, Difesa o Salute casuali. Ogni morte ti toglie i minerali B, un minerale C (lasciandone almeno uno) e divide la tua XP. Un’incursione senza morti può dare anche cibo A o A+, un seme (10%) o un Evolve M (1%). I giocatori offline alla fine ricevono la ricompensa la prossima volta che sono online.

## Prova rapida {#quick-test}

Su terreno aperto in Facile, Normale o Difficile, esegui questo comando e passa in Sopravvivenza:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Chi gestisce un server può modificare scoperta, velocità, raggio sicuro e frequenza diurna nelle [impostazioni del server](settings.md#server-settings).
