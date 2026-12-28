# Despertar

La incubadora convierte un fósil limpio en un Spectrobe vivo. El sonido que escucha justo al final decide su color.

!!! glance "De un vistazo"
    - **Necesita** Un fósil limpio y una señal de redstone
    - **Tiempo** 200 ticks, unos 10 segundos
    - **Color** Lo decide la señal del último tick
    - **Resultado** Un Spectrobe nuevo en el hueco del compañero o en el almacén

{{INCUBATOR_RECIPE}}

{{SHOT_INCUBATOR}}

## Prepara la máquina

!!! steps ""
    1. Coloca la incubadora con un hueco libre a su **izquierda**: ocupa dos bloques.
    2. Dale a cualquiera de las dos mitades una **señal de redstone**, por ejemplo una palanca o una antorcha de redstone.
    3. Úsala para abrir su pantalla.

No necesita combustible ni cables de energía: "Sin energía" solo significa que no le llega redstone.

## Despierta un fósil

!!! steps ""
    1. Mete un fósil limpio en la ranura y pulsa **Iniciar**.
    2. Mantenla con energía mientras se llena la barra. Si se queda sin energía, se pausa.
    3. Los últimos tres segundos hacen una cuenta atrás 3–2–1.
    4. El fósil se consume y el Spectrobe va al **hueco del compañero** si está vacío, o al **almacén**.

Solo quien lo inició puede cancelarlo con **Detener**, y el fósil no se pierde. Abrir la incubadora la reserva: nadie más puede abrirla ni romperla mientras está en uso, aunque te desconectes.

Si estás a más de 16 bloques o en otra dimensión cuando termina, un mensaje en el chat te dice qué Spectrobe ha despertado y dónde está la incubadora. Con [Jade](getting-started.md#integrations), mirar cualquiera de las dos mitades muestra el fósil, el progreso y el color previsto.

## Elige el color {#color}

La incubadora escucha los sonidos cercanos y los convierte en una señal de **0 a 16**. Solo cuenta el valor del **último tick**.

{{DIAGRAM_COLORS}}

- **El silencio** da la variante 0, los colores originales. El temporizador nunca necesita sonido.
- Los sonidos cercanos del juego (pasos, puertas, bloques musicales…) dan picos cortos.
- Un **tocadiscos** sonando a menos de 16 bloques da una señal constante que cambia según la canción y la distancia.
- El medidor muestra la señal actual, la variante prevista y de dónde viene. Míralo durante la cuenta atrás.

!!! tip "Usa tu micrófono"
    Por defecto la señal viene de los sonidos del juego. En **Esc → Spectrobes → Ajustes de despertar** puedes cambiar la entrada a tu **micrófono**, elegir el dispositivo, ajustar la sensibilidad y probarlo: habla bajo, normal o fuerte para cada color. El audio se queda en tu ordenador; solo se envía el nivel de la señal.

Puedes cambiar el color de un Spectrobe más adelante con [Chroma](minerals.md#chroma).

## Si no funciona {#if-it-does-not-work}

| Problema | Qué revisar |
| --- | --- |
| "Sin energía" | Tiene que llegar una señal de redstone a una de las dos mitades. |
| Iniciar está gris | Mete un fósil; puede que ya haya un despertar en marcha. |
| La barra está llena pero no llega nada | Quien lo inició debe estar conectado y la incubadora cargada y con energía. |
| El Spectrobe no aparece | Abre el [Prizmod](prizmod.md) y revisa el hueco del compañero. |
