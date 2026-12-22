# Getting started

## Requirements

| Component | Current requirement |
| --- | --- |
| Minecraft | 1.21.1 |
| Loader | NeoForge 21.1.219 or newer for Minecraft 1.21.1 |
| GeckoLib | 4.8.3 or newer for NeoForge 1.21.1 |
| Java | 21 |
| Curios API (optional extra slot) | 9.5.1+1.21.1 for NeoForge |

These requirements describe <!-- VERSION -->0.6.1-beta<!-- /VERSION -->. Match every download to **Minecraft 1.21.1 and NeoForge**; older mod releases have different requirements.

## Install

1. Create a Minecraft 1.21.1 instance with NeoForge.
2. Download Spectrobes Reforged from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged).
3. Install the matching GeckoLib dependency. A launcher may offer to install it automatically.
4. For a manual installation, place the mod and GeckoLib JAR files in that instance’s `mods` folder.
5. Launch the NeoForge profile and create a test world.

Do not leave multiple versions of Spectrobes Reforged in the same instance. Back up existing worlds before updating a beta mod.

## Craft your equipment

> **Added in 0.6.0-beta.1:** equipment recipes, dyeing and advancements. Update from 0.5.1-alpha to use them.

Use a crafting table. Expand the ingredient list to see the required quantities.

### White Prizmod

{{PRIZMOD_RECIPE}}


Produces one white Prizmod. Combine any Prizmod with one dye in a shapeless recipe to recolor it. All 16 colors are supported, including returning to white. Your collection belongs to the player, so recoloring does not erase it.

### Incubator

{{INCUBATOR_RECIPE}}


Produces one incubator. The ingredient is a **calibrated sculk sensor**, not a regular sculk sensor. This places survival access behind obtaining a sculk sensor and calibrating it. Crafting it does not supply power: place it and provide a redstone signal.

The recipe book unlocks the white Prizmod after obtaining iron, the incubator after obtaining a calibrated sculk sensor, and recoloring recipes after obtaining a Prizmod. These unlock conditions do not restrict manual crafting unless a server enables limited crafting.

For Creative testing, the existing `/give` commands still work. Try a Komainu fossil for your first awakening.

## Your first companion

1. Place the incubator with two horizontal spaces available.
2. Supply redstone power, for example from a nearby powered lever.
3. Open it, insert the Komainu fossil, and click its start button.
4. Keep it powered for about 10 seconds. Sounds affect color, not whether the timer advances.
5. Hold the Prizmod and use it to inspect the new entry.

If your child slot was empty, the awakened entry goes there; otherwise it goes into storage. The companion recovery check normally brings a child-slot Spectrobe into the world shortly afterward.

Continue with [awakening](awakening.md) for color control and [Prizmod management](prizmod.md).

## Optional integrations {#integrations}

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

Spectrobes Reforged works on its own; these mods add extra help when installed:

- **JEI** (Just Enough Items, 19.39 or a compatible 19.x for your NeoForge): an **Excavation** page shows what each raw specimen can reveal, and an **Awakening** page shows the species each fossil becomes. Minerals and Prizmods have information pages on how to use them.
- **Jade:** looking at an incubator shows the fossil inside, the awakening progress, the captured signal and the color it would give. Looking at a Spectrobe shows its stage, element and owner, plus its level and HP when the owner is online. Install Jade on the server as well to see the server-side details.

## Language and controls

Change the language in Minecraft’s language settings. Available translations are English, Spanish, French, German, Italian, and Brazilian Portuguese.

The default **Scan** key is **R**, under the Spectrobes Reforged controls category. Rebind it if another mod uses the same key.

## Multiplayer scope

Dedicated-server development checks cover startup, definitions, configuration, entity ticking and per-player access. See [settings and servers](settings.md) for setup and the remaining live multiplayer check.

## Excavation playtest {#excavation}

**0.6.2-beta.3**

Insert a raw fossil or a raw C/B/A/A+ mineral. Click three times to open the surface, then remove the environment cover with the matching tool. Hold and drag to excavate, clean thin sediment and debris with the blower, and extract from **90%**. **R** toggles the scanner; The ten Beyond the Portals tools are shown as icons around the central excavation area. **I** switches between excavation and inventory. Repair, Giga and Blast act once per click; Blast needs a second confirmation click. Hover a tool to read its purpose.

Manual recovery grants a separate excavation skill and records the exact type in your catalogue. Giga requires a previously recovered type and gives no skill XP or crown. Skill persists on death. Four repairs are shared by that specimen even if you move it to another table. Time, cover, layers, stress, heat, gas and progress follow the raw item. A perfect fossil crown needs **100%, no damage, within 60 active seconds**; it is preserved on awakening but does not yet enable adult evolution.

{{EXCAVATION_RECIPE}}



| Tool | Effect |
| --- | --- |
| {{TOOL_DRILL}} | Balanced rock removal. Keep moving; release or blow to reduce stress. |
| {{TOOL_BLOWER}} | Safely clears sand, the last thin layer, debris and gas. Also cools the site. |
| {{TOOL_RECOVERY}} | Repairs 10 integrity, up to four uses per specimen. Cannot restore a lost perfect crown. |
| {{TOOL_PITON}} | Breaks two rock layers over a wide area. Avoid exposed objects. |
| {{TOOL_FIRE}} | Melts the ice cover. Watch heat and cool with the blower. |
| {{TOOL_WATER}} | Removes the lava cover and cools the working area. |
| {{TOOL_VACUUM}} | Removes water and mud cover, cloudy debris and gas. |
| {{TOOL_BLOWER_S}} | Clears dust, gas, thin sediment and sand across the whole working surface. |
| {{TOOL_GIGA}} | Automatically uncovers a type you have already excavated manually. No skill XP or crown. |
| {{TOOL_BLAST}} | 50% chance of instant excavation, 50% chance of destruction. No skill XP or crown. Click twice to confirm. |

Stone, dirt and environmental covers use Minecraft’s block textures. Pale loose dust is visually distinct and the cursor hint names the material and suitable tool. Breaking a fossil or mineral consumes the specimen, clears its image and shows fragments with a loss notice. An unfinished excavation remains saved when closed; a failed outcome also remains clear when reopening the table.

### Geological pockets — 0.6.2-beta.6

Environmental deposits now create a small buried pocket with one central ore, rather than requiring an existing host block. Ice pockets (Flash) occur only in snowy/frozen biomes; sandstone (Corona) only in desert; red sandstone (Corona) only in badlands, wooded badlands and eroded badlands; mud (Aurora) only in swamp and mangrove swamp. All four families also include C/B/A/A+ minerals. Pockets are 5–7 blocks wide and 3–5 high, with their centre 5–9 blocks below the surface heightmap. They replace selected natural ground blocks, never air, fluids, other ores or logs. The central shell must fit in solid permitted ground and stay in its allowed biome family.

| ID | Fósil / Fossil | C / B / A / A+ |
| --- | --- | --- |
| `frozen` | `frozen_flash_fossil_ore` | `frozen_flashium_ore` |
| `sandy` | `sandy_corona_fossil_ore` | `sandy_coronium_ore` |
| `red_sandy` | `red_sandy_corona_fossil_ore` | `red_sandy_coronium_ore` |
| `muddy` | `muddy_aurora_fossil_ore` | `muddy_aurorium_ore` |

Fossils: 2 attempts per chunk. Mineral attempts: C 1/2, B 1/4, A 1/12, A+ 1/32 per chunk. Attempts can fail on unsuitable ground. Only newly generated chunks are affected. Existing ordinary temperature-based underground ores remain. Raw pieces keep their geology, including red sand/red sandstone in the excavation table; existing excavations retain their saved layers.




{{ITEM_CREDITS}}


## Settings

Open **Mods → Spectrobes Reforged → Config** for personal preferences. Rebind **R** (scan) and **G** (open Prizmod) under **Options → Controls → Key Binds**. G works with an equipped Prizmod or any Prizmod carried in your inventory or offhand; it does not grant free access without the item. Shortcuts do not fire while typing in chat or using another screen.

[Settings and servers](settings.md).


**Optional integration:** [Curios API 9.5.1+1.21.1 for NeoForge](https://modrinth.com/mod/curios/version/yohfFbgD) adds the extra equipment slot. **Without Curios**, carry a Prizmod in your inventory or offhand and open it with **G** or right-click, as before. For the extra slot in multiplayer, install Curios on both server and clients. Unequip the item into normal inventory before uninstalling Curios.

Open your inventory and use the **Curios equipment button**. Place any of the sixteen Prizmod colors in the **Prizmod** slot, then close the inventory and press **G**. It uses no normal inventory or armor slot. Carrying one in your inventory/offhand and right-clicking still work.


## Cooperative excavation {#cooperative-excavation}

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

The first player to open a table reserves it immediately. With multiple players online, choose **Private** or **Share (+3)** before working; solo sessions are private automatically. Sharing admits three additional players opening the table within 8 blocks. The shared session continues between specimens, so the next participant can deposit their own piece without everyone closing the interface.

Each specimen belongs to its depositor. Only that player can remove the raw specimen, extract the result and collect it. Ownership survives closing, disconnecting and server restarts. Hoppers and other players breaking the table cannot bypass it. Colored cursors and tool reservations still allow working with different tools simultaneously. Session management passes to another remaining participant when its leader leaves, without changing specimen ownership.

**E** closes the interface as in vanilla Minecraft. Use the tab buttons or **I** to change views.

There is **one output**, consumed/extracted once. Every eligible worker receives excavation skill XP and the catalogue entry once. Closing the interface preserves specimen progress. The server validates tool ownership, distance and actions. [Raid rules and rewards](vortices.md#encounter-rules).


Two different players must successfully use tools on the same specimen to earn the <img class="medal-icon" src="__GALLERY_ASSETS__/medals/coop.png" alt="Cooperative medal" width="16" height="16"> cooperative keepsake. Merely opening the table does not count. It persists on the clean fossil or mineral and on the awakened Spectrobe, alongside a possible crown. It changes no stats, XP or rewards.


[Shared excavation credit](advancements.md): only players who successfully worked on that specimen and are alive, online and within 8 blocks at extraction receive progress. A participating depositor receives normal XP; helpers receive half, with a minimum of 1 when there is a reward. Merely watching, depositing or extracting without working gives no XP or discovery credit. Automatic extraction grants no manual progress. There is still a single output item.


The updated table faces the placing player. A clean output item has priority on its recessed surface. A raw piece can wait in the input, but cannot be worked on until the clean output is collected; an empty table shows nothing.


The icons are named **Perfect medal** (<img class="medal-icon" src="__GALLERY_ASSETS__/medals/crown.png" alt="Perfect medal" width="16" height="16">) and **Cooperative medal** (<img class="medal-icon" src="__GALLERY_ASSETS__/medals/coop.png" alt="Cooperative medal" width="16" height="16">). Item tooltips show only these names; this guide contains their requirements.


## Handheld blower

Hold right-click: pushes mobs up to 5 blocks away. Cannot blow through walls; consumes durability.

## Portable field tools

These ten items now have crafting recipes and real uses outside the excavation table. The table still supplies its virtual tools without consuming these items. Recipes appear in [Minerals and recipes](minerals.md). Damaged tools can be combined using the vanilla repair recipe.

| Tool | Outside the excavation table |
| --- | --- |
| {{TOOL_DRILL}} | Drills stone and ores faster than a diamond pickaxe. Mining consumes durability. |
| {{TOOL_BLOWER}} | Hold right-click: pushes mobs up to 5 blocks away. Cannot blow through walls; consumes durability. |
| {{TOOL_RECOVERY}} | Hold right-click for 1.6 s: restores 2 hearts. 24 uses; 30 s cooldown. |
| {{TOOL_PITON}} | Mine a block: breaks a 3×3 plane oriented to your view. One durability per block; sneak to mine one block. |
| {{TOOL_FIRE}} | Hold right-click: melts ice and snow. Does not clean frozen ores. Consumes durability. |
| {{TOOL_WATER}} | Hold right-click: collects water, extinguishes fire and cools lava or magma. Sneak + right-click to pour water. Tank: 8 buckets. |
| {{TOOL_BLOWER_S}} | Hold right-click: wide 7-block gust pushes mobs and clears surface snow. Higher durability cost. |
| {{TOOL_VACUUM}} | Hold right-click: absorbs water sources and waterlogged blocks. Sneak + right-click to empty. Tank: 16 buckets. |
| {{TOOL_GIGA}} | Right-click an ore: retrieves a clean specimen already excavated manually. 85% integrity; 32 uses; no medals or excavation XP. |
| {{TOOL_BLAST}} | Right-click a block: places a charge with a 3 s fuse. Block radius: 2.5. Each deposit has a 50% chance to emerge clean or be lost. 16 charges; no medals. |

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

Hoppers cannot insert or extract items from either the excavation table or the incubator, even when idle. Opening an incubator reserves it: another player cannot open it or break either half while it is occupied. Closing an idle menu releases it; an awakening or transfer in progress remains reserved to its owner, including after disconnecting or saving the world.
