# Vortices

Black and violet Krawl vortices roam the surface. Touch one and a raid begins: defeat every wave to earn minerals and XP.

!!! glance "At a glance"
    - **Where** Outdoors in the Overworld, never near your bed
    - **Chase** Detects you at 64 blocks, moves at 5 blocks/s
    - **Raid** Three Krawl per player, up to 16 players
    - **Reward** Stat minerals and XP for every participant

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## How vortices appear {#discovery-in-survival}

While you are outdoors, the game checks every **20 seconds** with a **50% chance** to try placing a vortex **32–48 blocks** away on open natural ground. A check is not a guaranteed vortex: terrain, other players and nearby vortices can prevent it.

- Needs Easy, Normal or Hard difficulty and `doMobSpawning` on.
- Not while you are underground, in Creative or spectating.
- After you find one, or finish a raid, you get **60 quiet seconds**.
- An idle vortex disappears after 20 minutes.

## Safe home and calm days {#safe-home}

Until Spectrobes can fight, vortices stay away from where you live:

- **Safe home:** no vortex appears within **48 blocks** of your respawn point (bed or respawn anchor), and a chasing vortex gives up while you are inside that area.
- **Calm days:** during the day vortices are found **half as often**. Nights and thunderstorms keep the full chance.

## Krawl by biome {#krawl-by-biome}

The biome where a vortex appears fixes which Krawl it holds, for every wave.

| Climate | Krawl | Examples |
| --- | --- | --- |
| Hot | Blovant · Corona | Desert, savanna, badlands, jungles |
| Temperate | Viblova · Aurora | Plains, forests, swamps |
| Cold | Blova · Flash | Snowy biomes, taigas, frozen peaks |

Biomes outside the fossil biome lists use their temperature: **1.0 or warmer → Corona**, **below 0.2 → Flash**, otherwise Aurora. This includes modded biomes.

{{BIOMES}}

## The chase

A vortex follows you at about **5 blocks per second**: walking is not enough, sprinting is. It climbs one-block steps, slabs and stairs, but tall walls, water and cliffs can stop it. It keeps chasing up to **80 blocks** away if nobody else is closer. Arrows bounce off an idle vortex.

## Raids {#encounter-rules}

Touching a vortex starts a raid with a bar showing the remaining Krawl.

- Every living player within **32 blocks** joins and adds **three Krawl**, up to 16 players and 48 Krawl.
- Defeat **every Krawl from every wave** to win. Krawl drop nothing on their own; rewards are paid at the end.
- Alone, dying ends the raid without rewards. In a group, it continues while someone is alive, but your death penalty stays.
- Your Child waits safely stored during the raid and comes back afterwards.

| Players | C minerals each | B minerals each | XP each |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Minerals are random Power, Defense or Health. Each death removes your B minerals, one C mineral (keeping at least one) and divides your XP. A raid with no deaths can also give A or A+ food, a seed (10%) or an Evolve M (1%). Players who are offline at the end get their reward next time they are online.

## Quick test {#quick-test}

On open ground in Easy, Normal or Hard, run this and switch to Survival:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Server owners can change discovery, speed, safe radius and daytime frequency in the [server settings](settings.md#server-settings).
