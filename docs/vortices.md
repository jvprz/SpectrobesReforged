# Vortices

Black and violet Krawl vortices roam the surface. Touch one and a raid begins: defeat every wave to earn minerals and XP.

!!! glance "At a glance"
    - **Where** Outdoors in the Overworld, never near your bed
    - **Chase** Detects you at 40 blocks, moves at 3.5 blocks/s and gives up after 30 s
    - **Raid** Three Krawl per player, up to 16 players
    - **Reward** Stat minerals and XP for every participant

{{DIAGRAM_RAID}}

{{SHOT_VORTEX}}

## How vortices appear {#discovery-in-survival}

While you are outdoors, the game checks every **60 seconds** with a **50% chance** to try placing a vortex **26–36 blocks** away on open natural ground. At night that is about one vortex every 6–8 minutes. A check is not a guaranteed vortex: terrain, other players and nearby vortices can prevent it.

- Needs Easy, Normal or Hard difficulty and `doMobSpawning` on.
- Not while you are underground or under a roof, in Creative or spectating.
- After you find one, or finish a raid, you get **5 quiet minutes**.
- If you have not pressed anything for a minute (AFK), no new vortex appears for you.
- An idle vortex disappears after 20 minutes.

## Safe home and calm days {#safe-home}

Until Spectrobes can fight, vortices stay away from where you live:

- **Safe home:** no vortex appears within **48 blocks** of your respawn point (bed or respawn anchor), and only **half as many** up to 128 blocks. A chasing vortex gives up while you are inside the 48-block area.
- **Calm days:** during the day vortices are found **half as often**. Nights and thunderstorms keep the full chance.
- **Campfires:** a lit campfire within **32 blocks** makes vortices **75% rarer**. Several do not add up, and unlit ones do nothing.
- **Soul campfires:** a lit soul campfire within **32 blocks** does the opposite: vortices are **three times as likely**, by day as by night, and your quiet time after a vortex is cut to a third. A lit campfire and a soul campfire together cancel out.
- **Caves:** vortices never appear for you underground or under a roof, and a chasing vortex gives up when you get there.

## Krawl by biome {#krawl-by-biome}

The biome where a vortex appears sets its property. Each wave is one Krawl family, chosen at random, and its leader belongs to that property.

| Climate | Leader | Examples |
| --- | --- | --- |
| Hot | Corona · Blovant, Swar, Swarmec | Desert, savanna, badlands, jungles |
| Temperate | Aurora · Viblova, Petrova, Swatrap, Bagrax, Cacswar | Plains, forests, swamps |
| Cold | Flash · Blova, Pildova, Plasova, Moldova, Swar Flash, Swatrap Flash, Swatwig | Snowy biomes, taigas, frozen peaks |

Biomes outside the fossil biome lists use their temperature: **1.0 or warmer → Corona**, **below 0.2 → Flash**, otherwise Aurora. This includes modded biomes.

{{BIOMES}}

## The chase

A vortex follows you at about **3.5 blocks per second**: sprinting leaves it behind. It warns you when it appears and when it starts chasing. It climbs one-block steps, slabs and stairs, but tall walls, water and cliffs can stop it. If you get more than **48 blocks** away it loses you, and after **30 seconds** of chasing it gives up and dissipates. Arrows bounce off an idle vortex.

## Raids {#encounter-rules}

Touching a vortex starts a raid with a bar showing the remaining Krawl.

- Every living player within **32 blocks** joins and adds **three Krawl**, up to 16 players and 48 Krawl.
- The Krawl emerge **5–6 blocks** away in a burst of vortex gas and hold their attacks for **3 seconds**, so you can get ready.
- Defeat **every Krawl from every wave** to win. Krawl drop nothing on their own; rewards are paid at the end.
- Alone, dying ends the raid without rewards. In a group, it continues while someone is alive, but your death penalty stays.
- Your Child waits safely stored during the raid and comes back afterwards.
- With other players, the HUD lists the Spectrobes your raid allies have out, with a health bar.
- If no player in the raid stays within reach for **20 seconds**, or it lasts **10 minutes**, the raid is cancelled, also when you go far away.
- Winning heals your team and revives fainted members. A cancelled or failed raid does not.

| Players | C minerals each | B minerals each | XP each |
| --- | --- | --- | --- |
| 1 | 2 | 0 | 15 |
| 2 | 3 | 0 | 20 |
| 3 | 3 | 1 | 25 |
| 4–16 | 3 | 1 | 30 |

Minerals are random Power, Defense or Health. Each death removes your B minerals, one C mineral (keeping at least one) and divides your XP. A raid with no deaths can also give A or A+ food or a seed (10%). Players who are offline at the end get their reward next time they are online.

## Quick test {#quick-test}

On open ground in Easy, Normal or Hard, run this and switch to Survival:

```text
/summon spectrobesreforged:krawl_vortex ~10 ~ ~
```

Server owners can change discovery, speed, safe radius and daytime frequency in the [server settings](settings.md#server-settings).
