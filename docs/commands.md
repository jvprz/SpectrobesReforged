# Commands

Everything is under `/spectrobes`. `info` works for every player; the rest need operator rights or cheats on. Run them as a player, not from the server console.

## Companion report

```text
/spectrobes info
```

Shows your companion (species, color, level, stats and id), your team size and the mod, Minecraft and NeoForge versions. **Click the first line to copy it** and paste it into a bug report.

## Give a Spectrobe

```text
/spectrobes give <species> [color]
```

Adds a level 1 entry with base stats to your **storage**. The color is 0, 1 or 2 (default 0). Move it to the companion slot in the Prizmod to use it. It is registered in the Prizmod index, so it counts for the collection advancements.

```text
/spectrobes give komainu
/spectrobes give segu 2
```

## Heal equipped Spectrobes

```text
/spectrobes heal
```

Restores full HP to the companion slot and the six team slots. Storage is not affected.

## Find ruins and craters

```text
/spectrobes locate ruins
/spectrobes locate crater
```

Shows the nearest ancient ruins or meteorite crater within about 1,600 blocks. Click the coordinates to fill in a teleport command. `/locate` cannot find them because they are not structures. If that terrain has not been generated yet the result is a prediction: the site only appears there if the ground is level and dry enough.

## Vortices

```text
/spectrobes vortex spawn [blovant|viblova|blova]
/spectrobes vortex clear [radius]
```

`spawn` creates a vortex six blocks in front of you; add `blovant` (Corona), `viblova` (Aurora) or `blova` (Flash) to choose its Krawl, otherwise it uses the one of the biome. `clear` removes every vortex within 64 blocks, or the radius you give; a raid in progress is cancelled.

`/givespectrobe` and `/spectrobehealth` still work as shortcuts.

## Useful vanilla commands

```text
/give @s spectrobesreforged:white_prizmod
/give @s spectrobesreforged:incubator
/give @s spectrobesreforged:excavation_table
/give @s spectrobesreforged:komainu_fossil
/place feature spectrobesreforged:ancient_ruins
/place feature spectrobesreforged:meteor_crater
```

`/place feature` builds the site where you stand: use it on level, dry ground in a fossil biome.
