# Vórtices

Vórtices Krawl pretos e violeta vagam pela superfície. Toque em um e começa uma incursão: derrote todas as ondas para ganhar minerais e XP.

!!! glance "Visão geral"
    - **Onde** Ao ar livre no Overworld, nunca perto da sua cama
    - **Perseguição** Detecta você a 40 blocos, move-se a 3,5 blocos/s e desiste após 30 s
    - **Incursão** Três Krawl por jogador, até 16 jogadores
    - **Recompensa** Minerais de atributo e XP para cada participante

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## Como os vórtices aparecem {#discovery-in-survival}

Enquanto você está ao ar livre, o jogo verifica a cada **60 segundos**, com **50% de chance**, se coloca um vórtice a **26–36 blocos** em chão natural aberto. À noite, isso dá mais ou menos um vórtice a cada 6–8 minutos. Uma verificação não garante um vórtice: o terreno, outros jogadores e vórtices próximos podem impedir.

- Precisa da dificuldade Fácil, Normal ou Difícil e de `doMobSpawning` ativado.
- Não enquanto você está no subsolo ou sob um teto, no Criativo ou como espectador.
- Depois de encontrar um, ou terminar uma incursão, você tem **5 minutos de calma**.
- Se você está há um minuto sem apertar nada (AFK), não aparecem vórtices novos para você.
- Um vórtice parado desaparece após 20 minutos.

## Lar seguro e dias calmos {#safe-home}

Até os Spectrobes poderem lutar, os vórtices ficam longe de onde você mora:

- **Lar seguro:** nenhum vórtice aparece a menos de **48 blocos** do seu ponto de renascimento (cama ou âncora de renascimento), e só **metade** até 128 blocos. Um vórtice que persegue você desiste enquanto você estiver dentro dos 48 blocos.
- **Dias calmos:** durante o dia, os vórtices são encontrados com **a metade da frequência**. Noites e tempestades mantêm a chance completa.
- **Fogueiras:** uma fogueira acesa a até **32 blocos** deixa os vórtices **75% mais raros**. Várias não se somam, e apagadas não contam.
- **Fogueiras de almas:** uma fogueira de almas acesa a até **32 blocos** faz o contrário: os vórtices ficam **três vezes mais prováveis**, de dia como à noite, e sua pausa após um vórtice cai para um terço. Uma fogueira comum e uma de almas acesas juntas se anulam.
- **Cavernas:** no subsolo ou sob um teto nunca aparecem vórtices para você, e um que persegue você desiste quando você chega lá.

## Krawl por bioma {#krawl-by-biome}

O bioma onde um vórtice aparece define sua propriedade. Cada onda é de uma família de Krawl sorteada, e o líder tem essa propriedade.

| Clima | Líder | Exemplos |
| --- | --- | --- |
| Quente | Corona · Blovant, Swar, Swarmec | Deserto, savana, terras áridas, selvas |
| Temperado | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Planícies, florestas, pântanos |
| Frio | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Biomas nevados, taigas, picos congelados |

Biomas fora das listas de biomas de fósseis usam sua temperatura: **1.0 ou mais → Corona**, **abaixo de 0.2 → Flash**, caso contrário, Aurora. Isso inclui biomas de outros mods.

{{BIOMES}}

## A perseguição

Um vórtice segue você a cerca de **3,5 blocos por segundo**: correndo, você o deixa para trás. Ele avisa quando aparece e quando começa a perseguir. Sobe degraus de um bloco, lajes e escadas, mas muros altos, água e penhascos podem pará-lo. Se você se afastar mais de **48 blocos** ele perde você, e após **30 segundos** de perseguição ele desiste e se dissipa. Flechas ricocheteiam em um vórtice parado.

## Incursões {#encounter-rules}

Tocar um vórtice inicia uma incursão com uma barra que mostra os Krawl restantes.

- Todo jogador vivo a até **32 blocos** participa e adiciona **três Krawl**, até 16 jogadores e 48 Krawl.
- Os Krawl surgem a **5–6 blocos** numa nuvem de gás do vórtice e seguram os ataques por **3 segundos**, para você se preparar.
- Derrote **todos os Krawl de todas as ondas** para vencer. Os Krawl não soltam nada por conta própria; as recompensas são pagas no final.
- Sozinho, morrer encerra a incursão sem recompensas. Em grupo, ela continua enquanto alguém estiver vivo, mas sua penalidade por morte permanece.
- Seu Filhote espera guardado em segurança durante a incursão e volta depois.
- Com outros jogadores, o HUD lista os Spectrobes que seus aliados da incursão têm fora, com uma barra de vida.
- Se nenhum jogador da incursão ficar por perto por **20 segundos**, ou ela durar **10 minutos**, a incursão é cancelada, mesmo se você for para longe.
- Vencer cura sua equipe e revive os membros desmaiados. Uma incursão cancelada ou fracassada, não.

| Jogadores | Minerais C cada | Minerais B cada | XP cada |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Os minerais são de Poder, Defesa ou Vida aleatórios. Cada morte remove seus minerais B, um mineral C (mantendo pelo menos um) e divide seu XP. Uma incursão sem mortes também pode dar comida A ou A+ ou uma semente (10%). Jogadores que estiverem offline no final recebem a recompensa na próxima vez que entrarem.

## Teste rápido {#quick-test}

Em terreno aberto, no Fácil, Normal ou Difícil, execute isto e mude para o Sobrevivência:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Donos de servidor podem alterar a descoberta, a velocidade, o raio seguro e a frequência diurna nas [configurações do servidor](settings.md#server-settings).
