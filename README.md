<p align="center">
  <img src="title.png" alt="Spectrobes Reforged" width="700">
</p>

> A complete reimagining of the Spectrobes universe inside Minecraft.

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-informational)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-blue)
![Java](https://img.shields.io/badge/Java-21-orange)
![License](https://img.shields.io/badge/License-MIT-green)
![Status](https://img.shields.io/badge/Status-Beta-blue)
![Next](https://img.shields.io/badge/Next-0.9.0--beta-purple)

Spectrobes Reforged is a fan-made mod for **Minecraft 1.21.1
(NeoForge)** that recreates the exploration, excavation, revival and
creature progression systems from the original *Spectrobes* games while
adapting them to Minecraft's sandbox gameplay.

Rather than being a direct port, the mod is designed as a faithful
reinterpretation built specifically around Minecraft mechanics.

> **Release status:** the version on CurseForge is **0.7.0-beta**. This
> branch is **0.9.0-beta**, the last big step before **1.0**. It is not
> published yet; see [what's coming](#coming-in-090-beta).

------------------------------------------------------------------------

# Features

-   Fossil discovery and excavation, alone or cooperatively
-   Sound- or microphone-based Spectrobe awakening and companion scanning
-   Prizmod storage, team management, species index and player trading
-   Living Child companions with per-species personality
-   Survival equipment recipes, mineral feeding and translated advancements
-   Krawl enemies with JSON-driven definitions and pursuing vortex encounters
-   Biome-based world generation
-   Optional JEI and Jade integrations
-   Six languages: English, Spanish, French, German, Italian and Brazilian Portuguese
-   Modular and data-driven architecture

------------------------------------------------------------------------

# Coming in 0.9.0-beta

The road to 1.0 is **phase 1**: everything from finding a fossil to
raising a Child, up to (not including) evolution. 0.9.0-beta completes
that loop for multiplayer.

**Playing together**

-   Trade Spectrobes with nearby players from the Prizmod, with offer
    review, two-step confirmation and the awakener recorded as origin
-   Private or shared (+3) excavation tables; each specimen belongs to the
    player who placed it, and shared credit goes only to real helpers
-   Incubators reserved while in use; hoppers can no longer bypass tables
    or incubators
-   New "Better together" multiplayer advancement branch

**Companions**

-   Species index in the Prizmod with discovered species and colors
-   Fifteen species with their own designs (nine new), including an
    animated Inkana texture
-   Child greetings, short safe detours and per-species temperament,
    reactions, cry and carrying pose (defined in each species JSON)

**Exploration**

-   Personal scanner recharge shown on the HUD (`scanCooldownSeconds`)
-   Vortices keep 48 blocks away from respawn points and are half as
    frequent by day (`safeRadius`, `dayDiscoveryMultiplier`)
-   Mineral ores mine like the stone or deepslate around them

**Integrations and polish**

-   Optional JEI (excavation, awakening and info pages) and Jade
    (incubator and Spectrobe tooltips)
-   Lighter network sync for excavation and the Prizmod, cheaper rendering,
    Krawl reload fixes and request rate limits
-   Network protocol 22: servers and clients must update together

Full details: [upcoming features](docs/upcoming.md) and
[release notes](releases/0.9.0-beta.md).

------------------------------------------------------------------------

# Current Progress

## Implemented

-   Fossil generation and environmental deposits
-   Excavation table with ten tools and cooperative play
-   Fossil items, rarity and quality medals
-   Prizmod storage, species index and trading
-   Team and child companion slot management
-   Sound- and microphone-based incubator awakening
-   Mineral feeding, levels and training
-   Small vortex encounters and cooperative raids
-   JSON-based Krawl and Spectrobe systems
-   Custom entities using GeckoLib
-   Persistent data using Minecraft Codecs

## In Progress

-   Remaining Child designs (seven still use temporary art)
-   Evolution system (phase 2)
-   Combat balancing
-   Krawl nests
-   Laboratory mechanics

------------------------------------------------------------------------

# Project Architecture

``` text
common
├── compat        (optional JEI / Jade plugins)
├── config
├── content
├── event
├── feature
│   ├── audio
│   ├── excavation
│   ├── fieldtools
│   ├── incubator
│   ├── krawl
│   ├── mineral
│   ├── prizmod   (storage, sync, trade)
│   ├── progression
│   ├── scanner
│   ├── spectrobe
│   ├── trading
│   ├── training
│   └── vortex
├── gametest
├── network
├── registry
└── worldgen
```

Each gameplay system contains its own data models, loaders, parsers and
logic to keep the project modular and scalable.

------------------------------------------------------------------------

# Data-Driven Design

Most game content is loaded from JSON resources.

Current JSON systems include:

-   Krawls
-   Spectrobes, including each species' companion profile
-   Fossils
-   Minerals and excavation deposits

Adding new content usually requires only creating a new JSON definition
rather than modifying gameplay code.

------------------------------------------------------------------------

# Technology Stack

-   Java 21
-   NeoForge 21.1.219 for Minecraft 1.21.1
-   GeckoLib 4.8.3
-   Optional: Curios API **9.5.1+1.21.1 for NeoForge**, for the extra Prizmod slot. Without it, inventory/offhand + G and right-click still work.
-   Optional: JEI **19.x** and Jade **15.x**
-   Minecraft Codec API
-   Gradle
-   IntelliJ IDEA
-   JUnit 5

------------------------------------------------------------------------

# Testing

Run all tests with:

``` bash
gradlew test
```

In-game GameTests (excluded from the released jar) run with:

``` bash
gradlew runGameTestServer
```

Add `-PwithIntegrations=true` to run the client or GameTests with JEI and
Jade loaded. CI builds with and without Curios, runs the GameTests and
checks that the jar contains no development files.

------------------------------------------------------------------------

# Development Setup

``` bash
git clone https://github.com/jvprz/SpectrobesReforged.git
cd SpectrobesReforged
gradlew genIntellijRuns
```

Open the project in IntelliJ IDEA and launch the Minecraft Client run
configuration.

------------------------------------------------------------------------

# Roadmap

## Alpha (complete)

-   [x] Fossil system
-   [x] Prizmod
-   [x] JSON loaders
-   [x] Krawls
-   [x] Spectrobe revival
-   [x] Incubator

## Beta (current: 0.7.0 on CurseForge, 0.9.0 in development)

-   [x] Excavation
-   [x] Multiplayer polish
-   [ ] Own designs for every Child
-   [ ] Evolution
-   [ ] Combat
-   [ ] World structures

## 1.0

-   [ ] Phase 1 complete: awakening to evolution
-   [ ] Full Spectrobe roster
-   [ ] Boss encounters
-   [ ] Story progression

------------------------------------------------------------------------

# License

MIT License. See [LICENSE](LICENSE).

------------------------------------------------------------------------

# Credits

Original Spectrobes intellectual property belongs to Disney and Jupiter
Corporation.

Fan project developed by **JPrimee (@jvprz)**.


## Player wiki

Read the [player guide](docs/index.md) for installation, fossils, awakening, companions, scanning, minerals and current beta limitations. See [wiki maintenance and publishing](docs/README.md) to preview or deploy the website.
