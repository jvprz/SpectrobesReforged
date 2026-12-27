# Getting started

From a fresh install to your first companion in your first play session: all it takes is early materials, a geode and a fossil.

!!! glance "At a glance"
    - **Minecraft** 1.21.1 with NeoForge 21.1.219 or newer
    - **Required** GeckoLib 4.8.3+ and Java 21
    - **Optional** Curios (extra slot), JEI and Jade
    - **First goal** Craft a Prizmod and an incubator, then awaken a fossil

## Install

!!! steps ""
    1. Create a Minecraft **1.21.1** instance with **NeoForge**.
    2. Download Spectrobes Reforged from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
    3. Install **GeckoLib** for NeoForge 1.21.1. Most launchers offer to add it automatically.
    4. If you install by hand, put both JAR files in the instance's `mods` folder.
    5. Launch the game and create a world.

!!! warning "Before updating"
    Keep only one version of Spectrobes Reforged in the `mods` folder, and back up your worlds before updating. On a server, the server and every player must use the same version.

## Craft your equipment

You need three blocks and items to play. The recipe book unlocks each one as you progress, but you can always craft them by hand.

### Prizmod

Your collection device. It opens your Spectrobe storage, companion slot and team, and it is how you trade, check the index and feed minerals.

{{PRIZMOD_RECIPE}}

Combine a Prizmod with any dye to recolor it. Your collection belongs to you, not to the item, so recoloring or losing a Prizmod never erases your Spectrobes.

### Excavation table

Raw fossils must be cleaned here before they can awaken. See [Excavate](excavation.md).

{{EXCAVATION_RECIPE}}

### Incubator

Brings a clean fossil to life. It is made from early materials (glass, amethyst shards from a geode, redstone, iron and copper) and needs a redstone signal to run.

{{INCUBATOR_RECIPE}}

## Your first companion

!!! steps ""
    1. Mine a fossil ore with an iron pickaxe or better. Your companion can [scan for them](fossils.md#scanning) later; for the first one, look underground in any [fossil biome](fossils.md#where-to-look).
    2. Clean the raw fossil at the **excavation table** until it reaches at least 90%, then extract it.
    3. Place the **incubator** with a free space to its left and power it with redstone, for example a lever.
    4. Insert the clean fossil, press **Start** and keep it powered for about 10 seconds.
    5. Open your **Prizmod**: the new Spectrobe is in the companion slot and appears next to you.

!!! tip "Testing in Creative"
    `/give @s spectrobesreforged:komainu_fossil` gives a clean fossil that you can put straight into the incubator.

## Controls

| Key | Action |
| --- | --- |
| **R** | Your companion scans the ground |
| **G** | Opens your Prizmod (equipped or carried) |
| **Esc → Spectrobes** | HUD layout, preferences and feedback |

Rebind both keys in **Options → Controls → Key Binds → Spectrobes Reforged**. They do nothing while you type in chat or another screen is open.

## Optional mods {#integrations}

- **Curios API** ([9.5.1+1.21.1](https://modrinth.com/mod/curios/version/yohfFbgD)) adds a **Prizmod** slot that does not use your inventory. Without it, carry the Prizmod in your inventory or offhand. In multiplayer, install it on the server and every client.
- **JEI** shows what each raw specimen can reveal, which species each fossil awakens into, and how minerals and Prizmods work.
- **Jade** shows the fossil, progress and color inside an incubator, and the stage, element and owner of a Spectrobe.

Spectrobes Reforged works fully without any of them.

{{ITEM_CREDITS}}
