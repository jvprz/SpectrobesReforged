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
- Durante a incursão, o topo da tela mostra um painel roxo para cada Krawl ainda de pé, com vida e elemento; o líder de cada onda tem o nome em dourado. Com mais de seis Krawl, a fileira vira caixas pequenas e um «+N» conta os que não cabem.
- Enquanto você participa, o céu fica preto e roxo e uma névoa roxa te cerca. Jogadores fora da incursão não veem isso.
- Com outros jogadores, o HUD lista os Spectrobes que seus aliados da incursão têm fora, com uma barra de vida.
- Se nenhum jogador da incursão ficar por perto por **20 segundos**, ou ela durar **10 minutos**, a incursão é cancelada, mesmo se você for para longe.
- Sua equipe não se recupera sozinha. Use uma **cápsula de cura** (ferro, vidro, cobre e uma fatia de melancia reluzente): suba nela por 1 segundo com seu Prizmod e algum Spectrobe ferido na equipe, e em 3 segundos ela cura toda a equipe e revive os membros desmaiados.

{{HEALING_POD_RECIPE}}

- Os **soros** curam um Spectrobe: o básico 50 PS, o deluxe 150, o super 250 e o total toda a saúde. O soro de reviver cura e revive toda a equipe. Clique com o botão direito para usar no Spectrobe que está fora, ou use **Curar** no Prizmod. Perto de Krawl é preciso esperar 5 segundos entre soros. Eles empilham até 16.

{{SERUM_RECIPES}}

| Jogadores | Minerais C cada | Minerais B cada | XP cada |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Os minerais são de Poder, Defesa ou Vida aleatórios. Cada morte remove seus minerais B, um mineral C (mantendo pelo menos um) e divide seu XP. Uma incursão sem mortes também pode dar comida A ou A+ ou uma semente (10%). Jogadores que estiverem offline no final recebem a recompensa na próxima vez que entrarem.

## Batalhas {#battles}

Seu Spectrobe luta sozinho, mas pausa depois de cada golpe, então não consegue vencer uma incursão sem você: é preciso lutar ao lado dele.

- **Líder** 35% maior, 75% mais vida, 25% mais dano e Defesa, e mais difícil de empurrar
- **Dano** Um golpe causa a potência do movimento × o Ataque de quem ataca ÷ a Defesa do alvo × a vantagem de propriedade, com até 10% de variação. Vale nos dois sentidos, entre seu Spectrobe e os Krawl.
- **Vida** No mundo, um Spectrobe tem como vida um quinto dos seus PV. O dano recebido fica salvo no Prizmod.
- **Suas armas** As armas do Minecraft são neutras: causam o dano normal e ignoram propriedades.
- **Carga** Cada golpe que você acerta em um Krawl com um Spectrobe fora enche a carga dele, mais se a velocidade de carga for alta. Com a carga cheia, aperte **R** para liberar a habilidade no Krawl que você está olhando. O HUD mostra a carga.

| Atacante | Forte contra (×1,5) | Fraco contra (×0,67) |
| --- | --- | --- |
| Corona | Aurora | Flash |
| Aurora | Flash | Corona |
| Flash | Corona | Aurora |

A mesma propriedade causa dano normal. Um golpe forte solta faíscas brilhantes e um fraco, uma nuvem de fumaça.

## Teste rápido {#quick-test}

Em terreno aberto, no Fácil, Normal ou Difícil, execute isto e mude para o Sobrevivência:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Donos de servidor podem alterar a descoberta, a velocidade, o raio seguro e a frequência diurna nas [configurações do servidor](settings.md#server-settings).
