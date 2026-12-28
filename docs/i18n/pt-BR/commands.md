# Comandos

Tudo fica em `/spectrobes`. `info` funciona para qualquer jogador; o resto exige permissão de operador ou trapaças ativadas. Execute-os como jogador; só `raid` e `prizmod` também funcionam pelo console do servidor.

## Relatório do companheiro

```text
/spectrobes info
```

Mostra seu companheiro (espécie, cor, nível, atributos e id), o tamanho da equipe e as versões do mod, do Minecraft e do NeoForge. **Clique na primeira linha para copiá-lo** e cole-o em um relatório de erro.

## Dar um Spectrobe

```text
/spectrobes give <species> [color]
```

Adiciona ao seu **armazém** uma entrada de nível 1 com atributos base. A cor é 0, 1 ou 2 (padrão 0). Mova-a para o espaço de companheiro no Prizmod para usá-la. Ela fica registrada no índice do Prizmod, então conta para os progressos de coleção.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Curar Spectrobes equipados

```text
/spectrobes heal
```

Restaura todo o PV do espaço de companheiro e dos seis espaços de equipe. O armazém não é afetado.

## Encontrar ruínas e crateras

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Mostra as ruínas antigas ou a cratera de meteorito mais próximas em cerca de 1.600 blocos. Clique nas coordenadas para preencher um comando de teleporte. `/locate` não as encontra porque não são estruturas. Se esse terreno ainda não foi gerado, o resultado é uma previsão: o local só aparece se o chão for plano e seco o bastante.

## Vórtices

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` cria um vórtice seis blocos à sua frente; adicione `blovant` (Corona), `viblova` (Aurora) ou `blova` (Flash) para escolher o Krawl, senão ele usa o do bioma. `clear` remove todos os vórtices em 64 blocos, ou no raio indicado; uma incursão em andamento é cancelada.

`/givespectrobe` e `/spectrobehealth` continuam funcionando como atalhos.

## Incursões {#raids}

```text
/spectrobes raid list
/spectrobes raid cancel <player>
```

`list` mostra cada incursão ativa com a dimensão, a posição do vórtice, os jogadores, os Krawl restantes e o tempo decorrido. `cancel` cancela a incursão em que esse jogador está; ninguém recebe recompensas.

## Backups do Prizmod {#prizmod-backups}

```text
/spectrobes prizmod <player> show
/spectrobes prizmod <player> backups
/spectrobes prizmod <player> restore <file>
```

- `show` mostra a equipe do jogador com nível e PV, o Filhote dele e quantos tem de cada espécie.
- `backups` lista as cópias salvas dele, da mais recente para a mais antiga. Clique em uma para preencher o comando de restauração.
- `restore` substitui a coleção dele por essa cópia. Exige nível de permissão 3 e é recusado durante uma incursão ou uma troca. A coleção atual é salva antes como um novo backup, então uma restauração pode ser desfeita.

O jogador precisa estar online. O servidor salva uma cópia do Prizmod de cada jogador ao entrar, ao sair e a cada 30 minutos de jogo, só se ele tiver mudado. As cinco mais recentes de cada jogador ficam em `<world>/spectrobesreforged/prizmod_backups/<uuid>/`.

## Comandos vanilla úteis

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` constrói o local onde você está: use-o em terreno plano e seco, em um bioma de fósseis.
