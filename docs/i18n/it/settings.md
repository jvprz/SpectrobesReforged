# Impostazioni e server

Le preferenze personali cambiano solo il tuo gioco. Le impostazioni del mondo e del server decidono il gameplay per tutti.

!!! glance "Dove trovarle"
    - **Nel gioco** Esc → Spectrobes
    - **Elenco dei mod** Mod → Spectrobes Reforged → Config
    - **Il tuo file** `config/spectrobesreforged-client.toml`
    - **File del mondo** `<world>/serverconfig/spectrobesreforged-server.toml`

## Preferenze personali

| Impostazione | Predefinito | Effetto |
| --- | --- | --- |
| Particelle dei vortici | Alta | Densità delle particelle dei vortici |
| Volume effetti | 100% | Volume degli effetti del mod, dello scanner, del risveglio e dei suoni dei Krawl |
| Volume scanner | 100% | Solo i suoni dello scanner |
| Segnali dello scanner | Visivi e suoni | Mostra i segnali, riproduce i suoni, o entrambi |
| Spiegazioni di scavo | Attivo | Descrizioni più lunghe degli strumenti nel tavolo di scavo |
| Riduci movimento delle interfacce | Disattivo | Meno decorazioni in movimento nel tavolo di scavo e nel Prizmod |
| Mostra medaglie accanto al nome dello Spectrobe | Attivo | Mostra le medaglie accanto ai nomi degli Spectrobe |
| Ingresso del risveglio | Suoni del gioco | Controlla l’incubatrice con i suoni del gioco o con il microfono, con opzioni per dispositivo e sensibilità |

## HUD del compagno

Apri **Esc → Spectrobes → Posiziona HUD**. Trascina l’anteprima per spostarla, usa la rotella o − / + per ridimensionarla (50–150%, predefinito 100%), scegli l’angolo in cui si trova (in basso a sinistra di default; negli angoli in basso il cucciolo sta sopra la squadra, in quelli in alto sotto), oppure ripristinala. Accanto alla barra rapida sale sopra cuori e fame se li coprirebbe. Queste impostazioni vengono salvate sul tuo computer.

## Impostazioni del server {#server-settings}

In giocatore singolo il tuo mondo è il proprio server. Su un server dedicato, modifica il file del mondo e riavvia.

| Impostazione | Predefinito | Effetto |
| --- | --- | --- |
| Vortici naturali | Attivo | I vortici compaiono da soli. I vortici evocati funzionano sempre. |
| Intervallo di ricerca | 60 s | Tempo tra un controllo di scoperta e l’altro |
| Probabilità di tentativo | 0.5 | Probabilità che un controllo tenti di piazzare un vortice |
| Pausa personale | 5 min | Tempo di tranquillità dopo aver trovato un vortice o finito un’incursione |
| Velocità del vortice | 3,5 blocchi/s | Velocità con cui i vortici inseguono |
| Limite vortici caricati per dimensione | 32 | Numero massimo di vortici caricati per dimensione |
| `safeRadius` | 48 | Nessun vortice entro questa distanza da un punto di rinascita. 0 lo disattiva. |
| `dayDiscoveryMultiplier` | 0.5 | Probabilità di scoperta di giorno. 1 la rende uguale a quella notturna. |
| `scanCooldownSeconds` | 8 | Tempo di ricarica dello scanner, 0–60 secondi |
| `livingCompanions` | Attivo | Vita dei compagni: saluti, deviazioni e reazioni |
| `fetchMinerals` | Attivo | I compagni raccolgono i minerali vicini e te li portano |
| `mineralPatienceSeconds` | 30 | Quanto aspetta un compagno prima di mangiare un minerale che trasporta |
| `vortexDimensions` | `minecraft:overworld` | Dimensioni in cui i vortici compaiono da soli. I vortici evocati funzionano ovunque. |
| `vortexBiomeBlacklist` | Vuota | ID o tag (`#…`) dei biomi in cui i vortici non compaiono mai da soli. I vortici evocati non sono interessati. |
| `logTrades` | Attivo | Una riga nel log del server per ogni scambio del Prizmod completato |

### Combattimento {#battle-settings}

Regolano le [battaglie](vortices.md#battles) contro i Krawl.

| Impostazione | Predefinito | Effetto |
| --- | --- | --- |
| `typeAdvantage` | 1.5 | Danno contro la proprietà che batte |
| `typeDisadvantage` | 0.67 | Danno contro la proprietà che la batte |
| `krawlPower` | 0.6 | Quanto forte i Krawl colpiscono gli Spectrobe rispetto ai giocatori |
| `spectrobePower` | 2.4 | Potenza del colpo base di uno Spectrobe |
| `restBetweenMovesTicks` | 30 | Tick di attesa di uno Spectrobe della squadra dopo ogni mossa (20 tick = 1 s) |
| `abilityChargePerHit` | 12 | Carica dell’abilità, su 100, aggiunta da ogni tuo colpo a un Krawl |
| `abilityChargePerSpeedPoint` | 3 | Carica extra per colpo per ogni punto di velocità di carica |

## Multigiocatore

- Il server e tutti i giocatori devono usare la **stessa versione del mod**, con Minecraft 1.21.1, NeoForge, GeckoLib e Java 21.
- Installa **Curios** su entrambi i lati se vuoi lo slot del Prizmod.
- Il server verifica ogni azione del Prizmod, scambio, pasto e scansione, così i giocatori non possono agire sugli Spectrobe altrui.
- I dati di specie e Krawl si sincronizzano quando entri e dopo `/reload`.
- Il server conserva [backup del Prizmod](commands.md#prizmod-backups) automatici di ogni giocatore, che gli operatori possono ripristinare.
