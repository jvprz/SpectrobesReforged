# Configurações e servidores

As preferências pessoais só mudam o seu próprio jogo. As configurações do mundo e do servidor decidem a jogabilidade para todos.

!!! glance "Onde encontrá-las"
    - **No jogo** Esc → Spectrobes
    - **Lista de mods** Mods → Spectrobes Reforged → Configuração
    - **Seu arquivo** `config/spectrobesreforged-client.toml`
    - **Arquivo do mundo** `<world>/serverconfig/spectrobesreforged-server.toml`

## Preferências pessoais

| Configuração | Padrão | Efeito |
| --- | --- | --- |
| Partículas dos vórtices | Alta | Densidade de partículas dos vórtices |
| Volume de efeitos | 100% | Volume dos efeitos do mod, do scanner, do despertar e dos sons dos Krawl |
| Volume do scanner | 100% | Apenas os sons do scanner |
| Avisos do scanner | Visuais e som | Mostrar sinais, tocar sons ou ambos |
| Explicações de escavação | Ativado | Descrições mais longas das ferramentas na mesa de escavação |
| Reduzir movimento das interfaces | Desativado | Menos decoração em movimento na mesa de escavação e no Prizmod |
| Mostrar medalhas junto ao nome do Spectrobe | Ativado | Mostra as insígnias de medalha ao lado dos nomes dos Spectrobes |
| Entrada de despertar | Sons do jogo | Controla a incubadora com os sons do jogo ou com seu microfone, com opções de dispositivo e sensibilidade |

## HUD do companheiro

Abra **Esc → Spectrobes → Posicionar HUD**. Arraste a prévia para movê-lo, role ou use − / + para redimensioná-lo (50–150%, padrão 100%), escolha o canto em que ele fica (inferior esquerdo por padrão; nos cantos de baixo o filhote fica acima da equipe e nos de cima, abaixo), ou redefina-o. Ao lado da barra de itens, ele sobe acima dos corações e da fome se fosse cobri-los. Essas configurações ficam salvas no seu computador.

## Configurações do servidor {#server-settings}

No modo um jogador, seu mundo é o próprio servidor. Em um servidor dedicado, edite o arquivo do mundo e reinicie.

| Configuração | Padrão | Efeito |
| --- | --- | --- |
| Vórtices naturais | Ativado | Os vórtices aparecem sozinhos. Vórtices invocados sempre funcionam. |
| Intervalo de busca | 60 s | Tempo entre as verificações de descoberta |
| Probabilidade de tentativa | 0.5 | Chance de uma verificação tentar colocar um vórtice |
| Pausa pessoal | 5 min | Tempo de calma após encontrar um vórtice ou terminar uma incursão |
| Velocidade do vórtice | 3,5 blocos/s | A velocidade com que os vórtices perseguem |
| Limite de vórtices | 32 | Máximo de vórtices carregados por dimensão |
| `safeRadius` | 48 | Nenhum vórtice a esta distância de um ponto de renascimento. 0 desativa. |
| `dayDiscoveryMultiplier` | 0.5 | Chance de descoberta durante o dia. 1 a mantém igual à da noite. |
| `scanCooldownSeconds` | 8 | Tempo de recarga do scanner, 0–60 segundos |
| `livingCompanions` | Ativado | Vida dos companheiros: cumprimentos, desvios e reações |
| `fetchMinerals` | Ativado | Os companheiros pegam minerais próximos e os trazem para você |
| `mineralPatienceSeconds` | 30 | Quanto tempo um companheiro espera antes de comer um mineral que carrega |
| `vortexDimensions` | `minecraft:overworld` | Dimensões onde os vórtices aparecem sozinhos. Vórtices invocados funcionam em qualquer lugar. |
| `vortexBiomeBlacklist` | Vazia | IDs ou tags (`#…`) de biomas onde os vórtices nunca aparecem sozinhos. Vórtices invocados não são afetados. |
| `logTrades` | Ativado | Uma linha no log do servidor para cada troca do Prizmod concluída |

### Combate {#battle-settings}

Ajustam as [batalhas](vortices.md#battles) contra os Krawl.

| Configuração | Padrão | Efeito |
| --- | --- | --- |
| `typeAdvantage` | 1.5 | Dano contra a propriedade que ela vence |
| `typeDisadvantage` | 0.67 | Dano contra a propriedade que a vence |
| `krawlPower` | 0.6 | Força dos golpes dos Krawl nos Spectrobes em comparação com os jogadores |
| `spectrobePower` | 2.4 | Potência do golpe básico de um Spectrobe |
| `restBetweenMovesTicks` | 30 | Ticks que um Spectrobe da equipe espera depois de cada golpe (20 ticks = 1 s) |
| `abilityChargePerHit` | 12 | Carga de habilidade, de 100, que cada golpe seu em um Krawl adiciona |
| `abilityChargePerSpeedPoint` | 3 | Carga extra por golpe para cada ponto de velocidade de carga |

## Multijogador

- O servidor e todos os jogadores devem usar a **mesma versão do mod**, com Minecraft 1.21.1, NeoForge, GeckoLib e Java 21.
- Instale o **Curios** nos dois lados se quiser o espaço do Prizmod.
- O servidor verifica cada ação do Prizmod, troca, alimentação e escaneamento, para que os jogadores não possam agir sobre os Spectrobes dos outros.
- Os dados de espécies e Krawl são sincronizados quando você entra e após `/reload`.
- O servidor mantém [backups do Prizmod](commands.md#prizmod-backups) automáticos de cada jogador, que os operadores podem restaurar.
