<p align="center">
  <img src="art/brand/banner.png" alt="Spectrobes Reforged" width="820">
</p>

<p align="center">
  <b>Dig up the past. Awaken your companions.</b><br>
  A free, fan-made Minecraft mod inspired by Spectrobes.
</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged"><img src="https://img.shields.io/curseforge/dt/1473034?label=CurseForge&logo=curseforge&color=f16436" alt="CurseForge downloads"></a>
  <a href="https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged/files"><img src="https://img.shields.io/badge/version-0.9.0--beta-1f78d1" alt="Version 0.9.0-beta"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.21.1-62b47a" alt="Minecraft 1.21.1">
  <img src="https://img.shields.io/badge/NeoForge-21.1.219%2B-e06c2c" alt="NeoForge 21.1.219+">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-lightgrey" alt="MIT license"></a>
</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/spectrobes-reforged/files"><b>Download</b></a> ·
  <a href="https://jvprz.github.io/SpectrobesReforged/"><b>Website &amp; wiki</b></a> ·
  <a href="https://discord.gg/zCSxWk4CtJ"><b>Discord</b></a> ·
  <a href="https://x.com/SpectrobesMod"><b>X / Twitter</b></a> ·
  <a href="https://github.com/jvprz/SpectrobesReforged/issues"><b>Report a bug</b></a>
</p>

---

## About

**Spectrobes Reforged** brings the Spectrobes journey to Minecraft 1.21.1 (NeoForge). Dig up fossils, clean them at the excavation table, awaken them with sound and explore the world alongside your companions, alone or with friends.

It is a reinterpretation built around Minecraft's own mechanics rather than a port: every model, texture and sound is original, and the mod will always be free.

> **0.9.0-beta "Together Update"** is out, the last big step before 1.0. It completes Chapter 1, from fossil to awakened Child, for multiplayer. [What's new](https://jvprz.github.io/SpectrobesReforged/upcoming.html) · [Release notes](releases/0.9.0-beta.md)

## Gallery

<p align="center">
  <img src="art/brand/x-posts/01-aoi.png" width="49%" alt="Aoi blueprint">
  <img src="art/brand/x-posts/04-zoza.png" width="49%" alt="Zoza blueprint">
  <img src="art/brand/x-posts/02-ruins.png" width="49%" alt="Ancient ruins">
  <img src="art/brand/x-posts/05-crater.png" width="49%" alt="Meteor craters">
</p>

<p align="center"><a href="https://jvprz.github.io/SpectrobesReforged/gallery.html">See every Spectrobe in the blueprint gallery →</a></p>

## Features

| | |
|---|---|
| ⛏️ **Excavate** | Fossil ores in many biomes, depth-based rarity, ancient ruins and meteor craters. Clean specimens at the excavation table with ten field tools, alone or together. |
| 🔊 **Awaken** | Power an incubator with redstone. The sounds around it, or your microphone, decide your Spectrobe's color. |
| 💙 **Raise** | 22 Child species with their own temperament, cries and colors. Companions follow you, scan for fossils and grow by eating minerals. |
| 📟 **Prizmod** | Store your collection, track every species in the index, follow the explorer's guide and trade with nearby players. |
| 🌀 **Krawl vortices** | Dark vortices roam the surface. Touch one to fight a Krawl wave alone or as a group raid. |
| 🌍 **Six languages** | English, Spanish, French, German, Italian and Brazilian Portuguese, in the mod and on the wiki. |

## Install

1. Install **Minecraft 1.21.1** with **NeoForge 21.1.219** or newer.
2. Add **[GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib) 4.8.3+** and **Spectrobes Reforged** to your `mods` folder.
3. Optional: [Curios](https://www.curseforge.com/minecraft/mc-mods/curios) for an extra Prizmod slot, [JEI](https://www.curseforge.com/minecraft/mc-mods/jei) and [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) for recipes and tooltips.

The mod is needed on **both the server and every client**, with the same version. Back up your world before updating. The [getting started guide](https://jvprz.github.io/SpectrobesReforged/getting-started.html) walks you through your first fossil.

## Roadmap

| Chapter | Status |
|---|---|
| **1 · Awakening:** fossils, excavation, awakening, companions, multiplayer | 🟢 Almost done (0.9.0-beta) |
| **2:** evolution and Spectrobe combat | 🔒 To be revealed |
| **3** | 🔒 To be revealed |

Next on the way to **1.0**: rewards for completing the species index, original designs for the remaining species, and balance and polish.

## Community

- 💬 **[Discord](https://discord.gg/zCSxWk4CtJ):** share discoveries, get help and follow development.
- 🐦 **[X / Twitter](https://x.com/SpectrobesMod):** news and Spectrobe of the week.
- 🐞 **[Issues](https://github.com/jvprz/SpectrobesReforged/issues):** bug reports and suggestions. See [CONTRIBUTING](CONTRIBUTING.md) before opening one.

## For developers

<details>
<summary><b>Build, run and test</b></summary>

Requires Java 21.

```bash
git clone https://github.com/jvprz/SpectrobesReforged.git
cd SpectrobesReforged
./gradlew build            # builds the jar in build/libs and runs unit tests
./gradlew runClient        # launches a development client
./gradlew runGameTestServer  # in-game GameTests (not shipped in the jar)
```

Add `-PwithIntegrations=true` to load JEI and Jade in the client or GameTests. CI builds with and without Curios, runs the GameTests and checks that the jar contains no development files.

The player wiki lives in [`docs/`](docs) and is built by [`tools/wiki`](tools/wiki) into the website on GitHub Pages. See [docs/README.md](docs/README.md).

</details>

<details>
<summary><b>Project structure</b></summary>

```text
common
├── compat        optional JEI / Jade plugins
├── config
├── content       blocks, items, entities
├── feature
│   ├── excavation, fieldtools, incubator, mineral, scanner
│   ├── prizmod    storage, sync, trade, guide, index
│   ├── spectrobe  species data, companions, animation
│   ├── krawl, vortex, training, trading, progression
├── gametest
├── network
├── registry
└── worldgen      fossil sites, ruins, craters, ores
```

Most content is data-driven: Spectrobes (with their companion profiles), Krawl, fossils, minerals and excavation deposits are defined in JSON, so adding a species usually means adding files rather than code.

**Stack:** Java 21 · NeoForge 21.1.219 · GeckoLib 4.8.3 · Minecraft Codecs · JUnit 5 · Gradle.

</details>

## License and credits

Code released under the [MIT License](LICENSE). Developed by **JPrimee ([@jvprz](https://github.com/jvprz))**.

*Spectrobes Reforged is a free, unofficial fan project. The Spectrobes name and franchise belong to their respective owners, who are not affiliated with or endorse this mod. No part of the original games is included. Not an official Minecraft product; not approved by or associated with Mojang or Microsoft.*
