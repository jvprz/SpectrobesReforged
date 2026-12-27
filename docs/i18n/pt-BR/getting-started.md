# Primeiros passos

Da instalação ao seu primeiro companheiro já na primeira sessão de jogo: só são precisos materiais do começo, um geodo e um fóssil.

!!! glance "Visão geral"
    - **Minecraft** 1.21.1 com NeoForge 21.1.219 ou mais recente
    - **Obrigatório** GeckoLib 4.8.3+ e Java 21
    - **Opcional** Curios (espaço extra), JEI e Jade
    - **Primeira meta** Fabrique um Prizmod e uma incubadora e depois desperte um fóssil

## Instalação

!!! steps ""
    1. Crie uma instância do Minecraft **1.21.1** com **NeoForge**.
    2. Baixe o Spectrobes Reforged no [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
    3. Instale o **GeckoLib** para NeoForge 1.21.1. A maioria dos launchers oferece adicioná-lo automaticamente.
    4. Se instalar manualmente, coloque os dois arquivos JAR na pasta `mods` da instância.
    5. Abra o jogo e crie um mundo.

!!! warning "Antes de atualizar"
    Mantenha só uma versão do Spectrobes Reforged na pasta `mods` e faça backup dos seus mundos antes de atualizar. Em um servidor, o servidor e todos os jogadores devem usar a mesma versão.

## Fabrique seu equipamento

Você precisa de três blocos e itens para jogar. O livro de receitas desbloqueia cada um conforme você avança, mas você sempre pode fabricá-los manualmente.

### Prizmod

Seu dispositivo de coleção. Ele abre o armazém de Spectrobes, o espaço de companheiro e a equipe, e é com ele que você troca, consulta o índice e dá minerais.

{{PRIZMOD_RECIPE}}

Combine um Prizmod com qualquer corante para mudar a cor. Sua coleção pertence a você, não ao item, então mudar a cor ou perder um Prizmod nunca apaga seus Spectrobes.

### Mesa de escavação

Os fósseis brutos precisam ser limpos aqui antes de poder despertar. Veja [Escavar](excavation.md).

{{EXCAVATION_RECIPE}}

### Incubadora

Dá vida a um fóssil limpo. É feita com materiais do começo do jogo (vidro, fragmentos de ametista de um geodo, redstone, ferro e cobre) e precisa de um sinal de redstone para funcionar.

{{INCUBATOR_RECIPE}}

## Seu primeiro companheiro

!!! steps ""
    1. Minere um minério de fóssil com uma picareta de ferro ou melhor. Depois seu companheiro poderá [escaneá-los](fossils.md#scanning); para o primeiro, procure no subsolo de qualquer [bioma de fósseis](fossils.md#where-to-look).
    2. Limpe o fóssil bruto na **mesa de escavação** até chegar a pelo menos 90% e depois extraia-o.
    3. Coloque a **incubadora** com um espaço livre à esquerda e alimente-a com redstone, por exemplo com uma alavanca.
    4. Insira o fóssil limpo, pressione **Iniciar** e mantenha a energia por cerca de 10 segundos.
    5. Abra seu **Prizmod**: o novo Spectrobe está no espaço de companheiro e aparece ao seu lado.

!!! tip "Testando no Criativo"
    `/give @s spectrobesreforged:komainu_fossil` dá um fóssil limpo que você pode colocar direto na incubadora.

## Controles

| Tecla | Ação |
| --- | --- |
| **R** | Seu companheiro escaneia o solo |
| **G** | Abre seu Prizmod (equipado ou carregado) |
| **Esc → Spectrobes** | Layout do HUD, preferências e feedback |

Altere as duas teclas em **Opções → Controles → Atalhos do teclado → Spectrobes Reforged**. Elas não fazem nada enquanto você digita no chat ou com outra tela aberta.

## Mods opcionais {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) adiciona um espaço de **Prizmod** que não ocupa seu inventário. Sem ele, carregue o Prizmod no inventário ou na mão secundária. No multijogador, instale-o no servidor e em todos os clientes.
- **JEI** mostra o que cada peça bruta pode revelar, em qual espécie cada fóssil desperta e como funcionam os minerais e os Prizmods.
- **Jade** mostra o fóssil, o progresso e a cor dentro de uma incubadora, e o estágio, o elemento e o dono de um Spectrobe.

O Spectrobes Reforged funciona completamente sem nenhum deles.

{{ITEM_CREDITS}}
