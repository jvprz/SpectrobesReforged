# Despertar

A incubadora transforma um fóssil limpo em um Spectrobe vivo. O som que ela ouve bem no final decide a cor.

!!! glance "Visão geral"
    - **Precisa de** Um fóssil limpo e um sinal de redstone
    - **Tempo** 200 ticks, cerca de 10 segundos
    - **Cor** Definida pelo sinal no último tick
    - **Resultado** Um novo Spectrobe no seu espaço de companheiro ou no armazém

{{INCUBATOR_RECIPE}}

Combine uma incubadora com qualquer corante para mudar a cor.

{{INCUBATOR_DYE_RECIPES}}

{{SHOT_INCUBATOR}}

## Monte a máquina

!!! steps ""
    1. Coloque a incubadora: ela ocupa o bloco para onde você mira e o da **esquerda**, ou o da direita se a esquerda estiver ocupada, e precisa do espaço acima livre. Um bloco colocado em cima fica um bloco mais alto, como sobre uma laje. Botões e alavancas vão nas laterais e atrás.
    2. Dê a qualquer uma das metades um **sinal de redstone**, por exemplo com uma alavanca ou uma tocha de redstone.
    3. Use-a para abrir sua tela.

Ela não precisa de combustível nem de cabos de energia: a falta de energia só significa que ela não está recebendo redstone.

## Desperte um fóssil

!!! steps ""
    1. Coloque um fóssil limpo no espaço e pressione **Iniciar**.
    2. Mantenha a energia enquanto a barra enche. Sem energia, o processo pausa.
    3. Os três últimos segundos fazem a contagem 3–2–1.
    4. O fóssil é consumido e o Spectrobe vai para o seu **espaço de companheiro**, se estiver vazio, ou para o **armazém**.

Só o jogador que iniciou pode cancelar com **Parar**, e o fóssil não é perdido. Abrir a incubadora a reserva: ninguém mais pode abri-la ou quebrá-la enquanto estiver em uso, mesmo se você se desconectar.

Se você estiver a mais de 16 blocos ou em outra dimensão quando terminar, uma mensagem no chat diz qual Spectrobe despertou e onde está a incubadora. Com o [Jade](getting-started.md#integrations), olhar para qualquer uma das duas metades mostra o fóssil, o progresso e a cor prevista.

## Escolha a cor {#color}

A incubadora escuta os sons próximos e os transforma em um sinal de **0 a 16**. Só o valor no **tick final** importa.

{{DIAGRAM_COLORS}}

- O **silêncio** dá a variante 0, as cores originais. O som nunca é necessário para o cronômetro.
- Sons do jogo próximos (passos, portas, blocos musicais…) dão picos curtos.
- Um **toca-discos** tocando a até 16 blocos dá um sinal constante e variável, que depende da música e da distância.
- O medidor mostra o sinal atual, a variante prevista e a fonte. Observe-o durante a contagem.

!!! tip "Use seu microfone"
    Por padrão, o sinal vem dos sons do jogo. Em **Esc → Spectrobes → Configurações de despertar** você pode mudar a entrada para o seu **microfone**, escolher o dispositivo, ajustar a sensibilidade e testá-lo: fale baixo, normal ou alto para cada cor. O áudio fica no seu computador; só o nível do sinal é enviado.

Você pode mudar a cor de um Spectrobe depois com [Chroma](minerals.md#chroma).

## Se não funcionar {#if-it-does-not-work}

| Problema | O que verificar |
| --- | --- |
| Sem energia | Um sinal de redstone precisa chegar a uma das duas metades. |
| Iniciar está desativado | Insira um fóssil; outro despertar pode já estar em andamento. |
| A barra encheu, mas nada chega | O jogador que iniciou precisa estar online, e a incubadora carregada e com energia. |
| O Spectrobe não aparece | Abra o [Prizmod](prizmod.md) e verifique o espaço de companheiro. |
