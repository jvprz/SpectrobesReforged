# Vórtices

Vórtices Krawl pretos e violeta vagam pela superfície. Toque em um e começa uma incursão: derrote todas as ondas para ganhar minerais e XP.

!!! glance "Visão geral"
    - **Onde** Ao ar livre no Overworld, nunca perto da sua cama
    - **Perseguição** Detecta você a 64 blocos e se move a 5 blocos/s
    - **Incursão** Três Krawl por jogador, até 16 jogadores
    - **Recompensa** Minerais de atributo e XP para cada participante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Como os vórtices aparecem {#discovery-in-survival}

Enquanto você está ao ar livre, o jogo verifica a cada **20 segundos**, com **50% de chance**, se tenta colocar um vórtice a **32–48 blocos** de distância em terreno natural aberto. Uma verificação não garante um vórtice: o terreno, outros jogadores e vórtices próximos podem impedi-lo.

- Precisa da dificuldade Fácil, Normal ou Difícil e de `doMobSpawning` ativado.
- Não acontece enquanto você está no subsolo, no Criativo ou no modo espectador.
- Depois de encontrar um ou terminar uma incursão, você tem **60 segundos de calma**.
- Um vórtice parado desaparece após 20 minutos.

## Lar seguro e dias calmos {#safe-home}

Até os Spectrobes poderem lutar, os vórtices ficam longe de onde você mora:

- **Lar seguro:** nenhum vórtice aparece a menos de **48 blocos** do seu ponto de renascimento (cama ou âncora de renascimento), e um vórtice que persegue você desiste enquanto você estiver dentro dessa área.
- **Dias calmos:** durante o dia, os vórtices são encontrados com **a metade da frequência**. Noites e tempestades mantêm a chance completa.

## Krawl por bioma {#krawl-by-biome}

O bioma onde um vórtice aparece define quais Krawl ele contém, em todas as ondas.

| Clima | Krawl | Exemplos |
| --- | --- | --- |
| Quente | Blovant · Corona | Deserto, savana, terras áridas, selvas |
| Temperado | Viblova · Aurora | Planícies, florestas, pântanos |
| Frio | Blova · Flash | Biomas nevados, taigas, picos congelados |

Biomas fora das listas de biomas de fósseis usam sua temperatura: **1.0 ou mais → Corona**, **abaixo de 0.2 → Flash**, caso contrário, Aurora. Isso inclui biomas de outros mods.

{{BIOMES}}

## A perseguição

Um vórtice segue você a cerca de **5 blocos por segundo**: andar não basta, correr sim. Ele sobe degraus de um bloco, lajes e escadas, mas paredes altas, água e penhascos podem detê-lo. Ele continua perseguindo até **80 blocos** de distância se ninguém mais estiver mais perto. Flechas ricocheteiam em um vórtice parado.

## Incursões {#encounter-rules}

Tocar um vórtice inicia uma incursão com uma barra que mostra os Krawl restantes.

- Todo jogador vivo a até **32 blocos** participa e adiciona **três Krawl**, até 16 jogadores e 48 Krawl.
- Derrote **todos os Krawl de todas as ondas** para vencer. Os Krawl não soltam nada por conta própria; as recompensas são pagas no final.
- Sozinho, morrer encerra a incursão sem recompensas. Em grupo, ela continua enquanto alguém estiver vivo, mas sua penalidade por morte permanece.
- Seu Filhote espera guardado em segurança durante a incursão e volta depois.

| Jogadores | Minerais C cada | Minerais B cada | XP cada |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Os minerais são de Poder, Defesa ou Vida aleatórios. Cada morte remove seus minerais B, um mineral C (mantendo pelo menos um) e divide seu XP. Uma incursão sem mortes também pode dar comida A ou A+, uma semente (10%) ou um Evolve M (1%). Jogadores que estiverem offline no final recebem a recompensa na próxima vez que entrarem.

## Teste rápido {#quick-test}

Em terreno aberto, no Fácil, Normal ou Difícil, execute isto e mude para o Sobrevivência:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Donos de servidor podem alterar a descoberta, a velocidade, o raio seguro e a frequência diurna nas [configurações do servidor](settings.md#server-settings).
