# Solução de problemas

Respostas rápidas para os problemas mais comuns. Se o seu não estiver aqui, [relate-o](#report-an-issue).

## O jogo não abre

Confira o Minecraft **1.21.1**, um **NeoForge** recente, o **Java 21** e a versão do **GeckoLib** para **NeoForge 1.21.1**. Remova versões duplicadas do mod e teste uma instância limpa antes de culpar outro mod.

## Não consigo entrar em um servidor

O servidor e o seu jogo devem usar exatamente a mesma versão do Spectrobes Reforged.

## A incubadora está sem energia

Ela precisa de um sinal de redstone em qualquer uma das metades, não de combustível nem de cabos de energia. As duas metades devem estar intactas e a área carregada. Veja [Despertar](awakening.md#if-it-does-not-work).

## Meu companheiro sumiu

!!! steps ""
    1. Abra o Prizmod e confira se há um Filhote no espaço de companheiro.
    2. Espere alguns segundos: um companheiro sumido é trazido de volta automaticamente.
    3. Mova-o para o armazém e de volta para atualizá-lo.

Não use `/spectrobes give` para recuperá-lo: isso cria uma nova entrada.

## O scanner não faz nada

Confira se **R** está atribuída a **Escanear** e não a outro mod, se seu companheiro está fora e se você está perto dele. Ele também pode ainda estar recarregando: o HUD mostra os segundos restantes. Veja [escaneamento](fossils.md#scanning).

## Um mineral não tem efeito

Ele precisa ser usado no seu próprio companheiro. Os atributos podem já estar no máximo da espécie, ou o nível já alcançado. O diamante ainda não tem efeito.

## "Pronto para evoluir", mas nada acontece

A evolução ainda não é jogável. O progresso mostrado só compara minerais, nível e batalhas com os requisitos futuros.

## Relatar um problema {#report-an-issue}

Publique em **#bug-reports** no [Discord](https://discord.gg/zCSxWk4CtJ) ou abra uma [issue no GitHub](https://github.com/jvprz/SpectrobesReforged/issues) com:

- Versões do mod, do Minecraft, do NeoForge e do GeckoLib.
- Um jogador ou servidor, e quaisquer outros mods ou datapacks.
- Os passos exatos, o que você esperava e o que aconteceu.
- Capturas de tela e a parte relevante do `latest.log` ou do relatório de falha.

!!! warning "Antes de compartilhar um log"
    Remova informações pessoais, endereços de servidor, tokens e URLs de webhook.
