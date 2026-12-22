# Upcoming features

> **Not released yet.** Everything on this page is finished in development but is **not in the version on CurseForge (0.7.0-beta)**. It arrives with **0.9.0-beta**, the last big step before 1.0, and details may still change before then. Sections elsewhere in this wiki that describe these features carry a **Coming in 0.9.0-beta** note.

## Playing together {#multiplayer}

### Trade Spectrobes {#trading}

Two players within 8 blocks can swap Spectrobes from their Prizmods. Select **Trade**, pick a nearby player and send a request; the other player answers from their own Prizmod. Each side offers one Spectrobe from storage and reviews the other's species, variant, level, stats, quality and origin. Both select **Ready**, then **Confirm trade**. Changing an offer clears the confirmations.

Moving away, closing the Prizmod, dying or disconnecting cancels the trade and nobody loses anything. A completed trade plays two energy trails between the players. New awakenings record who awakened them, and that origin travels with the Spectrobe. [Full trading guide](prizmod.md#trading).

### Protected excavation tables {#excavation-tables}

The first player to open an excavation table reserves it. With other players online, choose **Private** or **Share (+3)** before working: sharing lets up to three more players within 8 blocks help. Each specimen belongs to the player who put it in; only they can remove it, extract the result and collect it, even after a restart. Hoppers and other players breaking the table cannot get around this.

Shared credit is fairer too: only players who actually worked on the specimen and are nearby when it is extracted get progress. The owner gets normal excavation XP and helpers get half. [Cooperative excavation](getting-started.md#cooperative-excavation).

### Reserved incubators {#incubators}

Opening an incubator reserves it. Another player cannot open it or break it while it is in use, and hoppers can no longer insert or remove items from incubators or excavation tables.

### Multiplayer advancements {#advancements}

A new **Better together** branch appears once two players are online at the same time, in LAN or on a server, and stays unlocked for that world. It has five goals: excavate together, recover a perfect-medal fossil together, complete a trade, win a vortex raid with two or more players, and earn all of them. [Advancement list](advancements.md#multiplayer-branch).

## Your companions {#companions}

### Species index {#species-index}

A new **Index** button in the Prizmod lists every species in number order. Species you have owned show their portrait and the three colors, filled in as you find each one; the rest appear as **???** silhouettes. Trading a Spectrobe away keeps its entry, and existing worlds fill the index from the Spectrobes you already own. [Species index](prizmod.md#species-index).

### Nine more species get their own designs {#designs}

**Fifteen species** now have their own model, texture and animations, up from six: Komainu, Spiko, Vilar, Segu, Inkana, Shakin, Zoza, Nagu, Dongor, Aoi, Bartor, Tenkro, Kubaku, Grilda and Masetto. See the [Spectrobe roster](spectrobes.md) and the [design gallery](gallery.md).

### Livelier children {#child-life}

With living companion behavior turned on, two idle children near their owners may walk up and greet each other for a few seconds, then wait 30–50 seconds before another meeting. Children also take short, safe detours while following you. None of this changes stats or gets in the way of scanning, feeding or following. Each species now has its own temperament, reaction speed, cry and carrying pose. [Child greetings](prizmod.md#child-greetings).

## Exploration {#exploration}

### Scanner recharge {#scanner}

After a scan, your scanner recharges for **8 seconds**. The timer is personal: switching your child or changing dimension does not reset it. The HUD shows **Scan [key]** when it is ready, the seconds left while it recharges, and **Busy** when your companion cannot scan right now, for example while it carries a mineral. Server owners can set it from 0 to 60 seconds with `scanCooldownSeconds`. The scan rings are also smoother and cheaper to draw.

### Safer home, calmer days {#vortices}

Until Spectrobes can fight, Krawl vortices keep away from where you live: no natural vortex appears within **48 blocks** of your bed or respawn anchor, and a vortex stops chasing you while you are inside that area. During the day, vortices are found half as often; nights and storms are unchanged. Both can be adjusted with `safeRadius` and `dayDiscoveryMultiplier`. [Safe home](vortices.md#safe-home).

### Mineral ores mine like stone {#ores}

Mineral ores now take as long to mine as the rock around them: stone ores like stone and deepslate ores like deepslate. Their particles and colors stay the same.

## Optional mods {#integrations}

- **JEI:** pages showing what each raw specimen can reveal at the excavation table, which species each fossil awakens into, and how to use minerals and Prizmods.
- **Jade:** look at an incubator to see the fossil, awakening progress, signal and color; look at a Spectrobe to see its stage, element and owner, plus level and HP when the owner is online.

Both are optional; Spectrobes Reforged keeps working without them. [Integration details](getting-started.md#integrations).

## Performance and fixes {#fixes}

- Excavation tables and the Prizmod send only what changed instead of the whole state, which helps busy servers.
- Lighter rendering for companions, Krawl, the HUD and the scan rings.
- Krawl keep their species, size and health correctly after reloading a world.
- Vortices left over from an unloaded encounter clean themselves up.
- Fewer repeated trade-request messages, and stricter limits on repeated feeding requests.
- The excavator villager has a refreshed look.
- This wiki has a new design.

## Before you update {#updating}

Your worlds and Spectrobes carry over. Because the network protocol changes, **the server and every player must use the same new version**: an updated client cannot join an older server, and the other way round.
