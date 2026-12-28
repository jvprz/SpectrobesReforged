# Train

Minerals level up your Spectrobes and raise their stats. Most come from excavating raw minerals; stat food comes from vortex raids.

!!! glance "At a glance"
    - **Feed** Use a mineral on your companion, or **Feed** in the Prizmod
    - **Level up** Elemental minerals: Coronium, Aurorium, Flashium
    - **Stats** Power, Defense, Health and combined minerals
    - **Cap** Level 100; stats stop at the species maximum

## Feeding rules

- Use a mineral on **your own living companion**, or choose **Feed** in the Prizmod.
- In Survival one item is used per successful feeding; Creative uses none.
- If nothing would change (stats already capped, or the right level reached), the mineral is **not used**.
- Stats always stay between the species' base and maximum values. A trade-off mineral can lower one stat, but never below base.

## Elemental minerals and XP {#levels}

**Coronium**, **Aurorium** and **Flashium** come in grades C, B, A, A+ and the rare S. Their family depends on where you mine them: Coronium in hot biomes, Aurorium in temperate and Flashium in cold ones.

| Grade | Level progress (matching property) | Other properties |
| --- | --- | --- |
| C | 10% | 5% |
| B | 20% | 10% |
| A | 40% | 20% |
| A+ | 60% | 30% |
| S | 100% | 50% |

Higher levels get less from each mineral:

{{DIAGRAM_XP}}

For example, a 10% mineral gives about 6% at level 50. 1% of newly mined A+ minerals turn out to be grade S.

## Stat minerals {#stat-minerals}

Power, Defense and Health train stats only and give no XP. They come from completed [vortex raids](vortices.md#encounter-rules), not from excavation. The table shows each change **before** the species limits apply; `MAX` sets that stat to its cap.

{{MINERALS}}

## Seeds and Evolve minerals

- **Seeds**: ATK +1, DEF +1 or HP +10. A Spectrobe can take one seed per level it has reached, up to 100 in total.
- **Evolve M / L / B** complete the minerals, level or battles requirement for a future evolution. Nothing is used if the requirement is missing or already met. **None of them evolves a Spectrobe yet.** They cannot be obtained until evolution arrives.

## Chroma {#chroma}

Use Chroma on a Spectrobe you own to change its color variant:

| Item | Result |
| --- | --- |
| `chroma_0` | Original colors (variant 0) |
| `chroma_1` | Variant 1 |
| `chroma_2` | Variant 2 |

It is only used if the color actually changes.

Chroma is a **rare find**: about one meteorite crater chest in ten holds one. Variants 1 and 2 turn up twice as often as the original-colors one.

## Mineral ores {#ores}

Mine them with an iron pickaxe or better. Each ore holds one elemental family; the grade is decided by depth.

{{MINERAL_ORES}}

## Mineral pouch {#mineral-pouch}

A tinted bundle that holds up to **256 minerals** of any kind, raw or refined, including seeds and Chroma. Other items stay out.

- Right-click it in your inventory to put minerals in or take them out, like a bundle.
- Minerals you pick up go into it first, and so do the ones your companion brings you. When it is full they go to your inventory.
- **Feed** in the Prizmod also lists the minerals inside it.

{{POUCH_RECIPE}}

## Crafting recipes {#crafting-recipes}

{{RECIPES}}

## All minerals and discoveries {#catalog}

Items marked *prepared* already exist but have no use or source yet; they are waiting for later chapters.

{{DISCOVERY_ITEMS}}
