# Spectrobes Reforged

Full notes for each version are in [`releases/`](releases/).

## v1.0.0 - Awakening

Completes phase 1: fossils, excavation, awakening, companions and defence against the Krawl. Evolution and Spectrobe battles come in the next chapter. Full notes: [releases/1.0.0.md](releases/1.0.0.md).

- **Krawl:**
  - Twelve new Krawl (sixteen in all) in two families, Blova and Swar. Zepi only appears from its spawn egg.
  - Each Krawl has its own attack:
    - Petrova and Pildova slam the ground.
    - Moldova releases spores.
    - Swatwig strikes three times in a row.
    - Plasova fires from range and backs away.
    - Swarmec throws bombs that blink and mark their blast ring, with less damage towards the edge.
  - No friendly fire between Krawl. Each species has its own voice pitch.
- **Vortex waves:**
  - Each wave is one family, with a bigger, tougher leader of the biome's property.
- **Vortex pacing:**
  - A check every 60 s, with 5 min of quiet time after each vortex, and half as many by day.
  - None for AFK players, underground or under a roof, or within 48 blocks of the respawn point. Half as many up to 128 blocks.
  - Campfires calm vortices and soul campfires attract them.
  - A message announces each new vortex.
- **Vortex chase and raids:**
  - The chase runs at 3.5 blocks/s and gives up after 30 s.
  - Krawl emerge 5–6 blocks away and hold their attacks for 3 s.
  - Reworked vortex model and particles.
- **Prism cubes:** twenty cubes, eighteen of which act as 16-block beacons. Common cubes come from site chests; Rare and Epic cubes are advancement rewards.
- **Progression:**
  - The incubator is crafted from early materials (amethyst and redstone instead of a calibrated sculk sensor).
  - The creative tab and JEI only list what this chapter can obtain.
  - Chroma minerals are a rare meteorite crater find.
  - Evolve M no longer drops from vortices.
- **New content:**
  - Final models for Danawa, Gejio, Harumi, Kasumi, Mesa, Mossari, Samukabu and Masetto, and a Dongor rework.
  - 27 synthesized sound effects.
  - Clearer excavation screen.
  - `/spectrobes` command tree.
  - New collection, property, color and site advancements.
- **Compatibility:**
  - Network protocol 23.
  - Renamed vortex settings (`discoveryIntervalSeconds`, `discoveryCooldownSeconds`, `chaseSpeed`), so existing worlds use the new defaults.

## v0.9.0-beta - 2026-12-25 - Together Update

The last big step before 1.0, completing phase 1 for multiplayer. Full notes: [releases/0.9.0-beta.md](releases/0.9.0-beta.md).

- **Multiplayer:**
  - Prizmod trading between nearby players.
  - Private or shared excavation tables, with per-specimen ownership.
  - Reserved incubators.
  - A "Better together" advancement branch.
- **Prizmod:**
  - An explorer's guide.
  - A species index.
  - Original cries for all 22 species.
- **Companions:**
  - Hovering companions.
  - Nine new designs.
  - Children greet each other and roam safely.
- **Exploration:**
  - Fossil rarity decided at mining, by depth.
  - Favorite biomes.
  - Ancient ruins and meteorite craters.
  - Scanner recharge.
  - Field tools with their own sounds.
  - Advanced tools sold by excavator villagers.
- **Vortices:** safe home around the respawn point and calmer days.
- **Integrations:** optional JEI and Jade.
- **Performance and protocol:** diff-based syncing and cheaper rendering. Network protocol 22.

## v0.7.0-beta - 2026-10-28 - Excavation Update

Full notes: [releases/0.7.0-beta.md](releases/0.7.0-beta.md).

- **Excavation:**
  - Fossil and mineral ores yield raw specimens, which you clean at the new excavation table.
  - Ten tools, persistent progress and cooperative digging with medals.
- **Collection:**
  - Levels up to 100 and mineral feeding.
  - Individual quality.
  - A redesigned Prizmod.
  - Data for all 22 Child species.
- **World:**
  - New deposits in blue ice, sandstone, red sandstone and mud.
  - Cooperative vortex raids with a boss bar and three Krawl per player.
- **Equipment and HUD:**
  - A polished incubator interface.
  - An optional Curios slot.
  - A companion HUD with a visual editor.
  - A handheld blower.
  - Client preferences.
- **Wiki and protocol:** six-language wiki with historical editions. Network protocol 6.

## v0.6.1-beta - 2026-10-23

- Replaced the procedural vortex funnel with an animated 12-cube model and a purple texture atlas with consistent square texels.
- Added dense, orbiting black and violet gas, intermittent Krawl-style particle bursts and ground particles while moving.
- Vortices spawned in the air descend to the ground without needing a pursuit target; settling no longer cancels ledge climbs.
- Encounters now spawn three Blovant (Corona) in hot biomes, three Viblova (Aurora) in temperate biomes, or three Blova (Flash) elsewhere, using the existing biome tags at the catch location.
- Completing a vortex now drops 15 XP as orbs near its owner, in addition to the existing two tier-C mineral items.
- Updated the player wiki for the current visuals, biome encounters and rewards.

Minecraft 1.21.1 / NeoForge 21.1.219+ / GeckoLib 4.8.3+ / Java 21.

## v0.6.0-beta.1 — 2026-10-22

### Krawl encounters
- Replaced the single-Krawl kill milestone with one Complete a Vortex advancement, awarded only for encounter victory. Existing vortex completions retain their internal advancement ID.
- Improved terrain-following over one-block ledges, slabs and stairs, with client position interpolation.
- Added distinct battle-start and victory sound events using vanilla audio, with localized subtitles.
- Added subtle shadow/violet particles to the continuous vortex funnel.
- Scanner companions now hide during vortex combat and return after the enemies are defeated or the encounter is cancelled; saved stats remain intact.
- Added small mesh-rendered Krawl vortices that pursue nearby players and trigger encounters on contact.
- Added a finite three-Blova encounter, two-mineral reward, saved progress, cancellation and orphan cleanup.
- Added rare surface discovery for Survival players and a summon command for testing.
- Vortices dissolve on contact, spawn three Blova around the caught player and drop the final reward in front of them, with translated encounter messages.
- Added the translated Complete a Vortex advancement and vortex wiki guide.

### Added
- Survival crafting recipes for the white Prizmod and incubator.
- Shapeless Prizmod recoloring recipes for all sixteen colors.
- Recipe-book unlocks and a ten-node advancement tree, translated into all six supported languages.
- Action-based milestones for awakening, scanning, mineral feeding, Chroma and awakening all six supported species.
- Updated player wiki with equipment recipes and advancement requirements.

## v0.5.1-alpha

### Added
- Spanish, French, German, Italian and Brazilian Portuguese translations.
- Localized Prizmod tooltips, mineral descriptions, item and block names, and player messages.
- Automated checks for translation completeness and message placeholders.

### Fixed
- Spectrobe species reloads now apply changed definitions and remove deleted species.
- Invalid species JSON roots are reported without aborting the remaining definitions.

### Improved
- Scanner block searches are spread across ticks to reduce single-frame work.
- Scanner particles now update independently of frame rate.
- Reduced repeated entity searches and expired wave processing in scanner rendering.
- Unified Prizmod snapshot construction and separated incubator music logic.
- Translated team headings fit within the Prizmod interface.

### Compatibility
- Minecraft 1.21.1, NeoForge, Java 21.
- Requires GeckoLib for NeoForge 1.21.1.
- Alpha release.


## v0.3.0-alpha

### Added
- JSON driven spectrobe species system
- Mineral stat modification system
- Evolution mineral counter
- Particle and sound feedback when feeding minerals
- Species loader via datapack reload listener

### Improved
- Prizmod tooltip now shows stat base and mineral bonus
- Stats now clamp between base and max values
- Species registry now supports dynamic JSON loading

### Technical
- Removed hardcoded species logic
- Added SpectrobeSpeciesLoader
- Improved Prizmod data synchronization