# Próximas novidades

> **Ainda não publicado.** Tudo nesta página está pronto no desenvolvimento, mas **não está na versão do CurseForge (0.7.0-beta)**. Chega com a **0.9.0-beta**, o último grande passo antes da 1.0, e alguns detalhes ainda podem mudar.

## Jogar junto {#multiplayer}

### Trocar Spectrobes {#trading}

Dois jogadores a até 8 blocos podem trocar Spectrobes pelos seus Prizmods. Escolha **Trocar**, selecione um jogador próximo e envie o pedido; o outro responde pelo próprio Prizmod. Cada um oferece um Spectrobe do armazenamento e confere espécie, variante, nível, atributos, qualidade e origem do outro. Os dois escolhem **Pronto** e depois **Confirmar troca**. Mudar uma oferta apaga as confirmações.

Afastar-se, fechar o Prizmod, morrer ou desconectar cancela a troca sem perdas. Uma troca concluída faz dois rastros de energia viajarem entre os jogadores. Novos despertares registram quem os despertou, e essa origem acompanha o Spectrobe.

### Mesas de escavação protegidas {#excavation-tables}

O primeiro jogador que abre uma mesa de escavação a reserva. Com outros jogadores online, escolha **Privada** ou **Compartilhar (+3)** antes de trabalhar: compartilhar deixa até mais três jogadores a até 8 blocos ajudarem. Cada peça pertence a quem a colocou; só essa pessoa pode retirá-la, extrair o resultado e coletá-lo, mesmo depois de reiniciar. Nem funis nem quebrar a mesa contornam isso.

O crédito compartilhado também ficou mais justo: só progride quem realmente trabalhou na peça e está perto na extração. O dono recebe a experiência normal, e os ajudantes, metade.

### Incubadoras reservadas {#incubators}

Abrir uma incubadora a reserva. Outro jogador não pode abri-la nem quebrá-la enquanto está em uso, e os funis não conseguem mais colocar ou tirar itens de incubadoras e mesas de escavação.

### Conquistas multijogador {#advancements}

Um novo ramo, **Melhor juntos**, aparece quando dois jogadores estão online ao mesmo tempo, em LAN ou servidor, e fica desbloqueado naquele mundo. Ele tem cinco objetivos: escavar juntos, recuperar juntos um fóssil com medalha perfeita, concluir uma troca, vencer uma incursão de vórtice com dois ou mais jogadores e conseguir todos. Veja as [conquistas](advancements.md).

## Seus companheiros {#companions}

### Índice de espécies {#species-index}

Um novo botão **Índice** no Prizmod lista todas as espécies por número. As que você já teve mostram retrato e as três cores, preenchidas conforme você as encontra; as demais aparecem como silhuetas **???**. Trocar um Spectrobe mantém sua entrada, e mundos existentes preenchem o índice com os Spectrobes que você já tem.

### Mais nove espécies com design próprio {#designs}

**Quinze espécies** agora têm modelo, textura e animações próprios, contra seis antes: Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda e Masetto. Veja a [lista de Spectrobes](spectrobes.md) e a [galeria](gallery.md).

### Childs mais vivos {#child-life}

Com o comportamento de companheiro vivo ativado, dois Childs parados perto dos donos podem se aproximar e se cumprimentar por alguns segundos, e depois esperam 30–50 segundos até outro encontro. Eles também fazem pequenos desvios seguros enquanto seguem você. Nada disso muda atributos ou atrapalha escaneamento, alimentação ou acompanhamento. Cada espécie agora tem seu próprio temperamento, velocidade de reação, grito e jeito de carregar minerais.

## Exploração {#exploration}

### Recarga do scanner {#scanner}

Depois de escanear, o scanner recarrega por **8 segundos**. O tempo é pessoal: trocar de Child ou de dimensão não o reinicia. O HUD mostra **Scanner [tecla]** quando está pronto, os segundos restantes durante a recarga e **Ocupado** quando o companheiro não pode escanear, por exemplo se estiver carregando um mineral. Quem administra o servidor pode ajustar de 0 a 60 segundos com `scanCooldownSeconds`. Os anéis do escaneamento também ficaram mais suaves e leves de desenhar.

### Lar seguro e dias mais calmos {#vortices}

Enquanto os Spectrobes não puderem lutar, os vórtices Krawl ficam longe de onde você mora: nenhum vórtice natural aparece a menos de **48 blocos** da sua cama ou âncora de renascimento, e um vórtice para de perseguir você enquanto estiver nessa área. De dia, os vórtices são encontrados metade das vezes; à noite e em tempestades, nada muda. As duas coisas se ajustam com `safeRadius` e `dayDiscoveryMultiplier`. Veja os [vórtices](vortices.md).

### Minérios de minerais quebram como pedra {#ores}

Os minérios de minerais agora levam o mesmo tempo para quebrar que a rocha em volta: os de pedra como pedra e os de ardósia profunda como ardósia profunda. Partículas e cores continuam iguais.

## Mods opcionais {#integrations}

- **JEI:** páginas com o que cada peça bruta pode revelar na mesa de escavação, a espécie que cada fóssil desperta e como usar minerais e Prizmods.
- **Jade:** ao olhar uma incubadora você vê o fóssil, o progresso do despertar, o sinal e a cor; ao olhar um Spectrobe, o estágio, o elemento e o dono, além de nível e PS se o dono estiver online.

Os dois são opcionais; Spectrobes Reforged funciona sem eles.

## Desempenho e correções {#fixes}

- Mesas de escavação e o Prizmod enviam só o que mudou em vez do estado inteiro, aliviando servidores movimentados.
- Desenho mais leve de companheiros, Krawl, HUD e anéis de escaneamento.
- Os Krawl mantêm espécie, tamanho e vida ao recarregar um mundo.
- Vórtices órfãos de um encontro descarregado se removem sozinhos.
- Menos mensagens repetidas de pedido de troca e limites mais rígidos para pedidos de alimentação repetidos.
- O aldeão escavador ganhou um visual novo.
- Esta wiki ganhou um novo design.

## Antes de atualizar {#updating}

Seus mundos e Spectrobes são mantidos. Como o protocolo de rede muda, **o servidor e todos os jogadores precisam usar a mesma versão nova**: um cliente atualizado não entra em servidor antigo, nem o contrário.
