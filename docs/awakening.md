# Awaken

The incubator turns a clean fossil into a living Spectrobe. The sound it hears at the very end decides the color.

!!! glance "At a glance"
    - **Needs** A clean fossil and a redstone signal
    - **Time** 200 ticks, about 10 seconds
    - **Color** Set by the signal on the last tick
    - **Result** A new Spectrobe in your companion slot or storage

{{INCUBATOR_RECIPE}}

Combine an incubator with any dye to change its color.

{{INCUBATOR_DYE_RECIPES}}

{{SHOT_INCUBATOR}}

## Set up the machine

!!! steps ""
    1. Place the incubator: it takes the block you point at and the one to its **left**, or to its right if the left is blocked, and needs the space above free. A block you place on top goes one block higher, as on a slab. Buttons and levers go on its sides and back.
    2. Give either half a **redstone signal**, for example a lever or a redstone torch.
    3. Use it to open its screen.

It needs no fuel or energy cables: "No power" just means it is not receiving redstone.

## Awaken a fossil

!!! steps ""
    1. Put a clean fossil in the slot and press **Start**.
    2. Keep it powered while the bar fills. Losing power pauses it.
    3. The last three seconds count down 3–2–1.
    4. The fossil is consumed and the Spectrobe goes to your **companion slot** if it is empty, or to **storage**.

Only the player who started can cancel it with **Stop**, and the fossil is not lost. Opening the incubator reserves it: nobody else can open or break it while it is in use, even if you disconnect.

If you are more than 16 blocks away or in another dimension when it finishes, a chat message tells you which Spectrobe awoke and where the incubator is. With [Jade](getting-started.md#integrations), looking at either half shows the fossil, progress and predicted color.

## Choose the color {#color}

The incubator listens to nearby sounds and turns them into a signal from **0 to 16**. Only the value on the **final tick** matters.

{{DIAGRAM_COLORS}}

- **Silence** gives variant 0, the original colors. Sound is never needed for the timer.
- Nearby game sounds (footsteps, doors, note blocks…) give short peaks.
- A **jukebox** playing within 16 blocks gives a steady, changing signal that depends on the song and the distance.
- The meter shows the current signal, the predicted variant and its source. Watch it during the countdown.

!!! tip "Use your microphone"
    By default the signal comes from in-game sounds. In **Esc → Spectrobes → Awakening Settings** you can switch the input to your **microphone**, pick the device, adjust its sensitivity and test it: speak quietly, normally or loudly for each color. The audio stays on your computer; only the signal level is sent.

You can change a Spectrobe's color later with [Chroma](minerals.md#chroma).

## If it does not work {#if-it-does-not-work}

| Problem | What to check |
| --- | --- |
| "No power" | A redstone signal must reach one of the two halves. |
| Start is greyed out | Insert a fossil; another awakening may already be running. |
| The bar is full but nothing arrives | The player who started must be online, and the incubator loaded and powered. |
| The Spectrobe does not appear | Open the [Prizmod](prizmod.md) and check the companion slot. |
