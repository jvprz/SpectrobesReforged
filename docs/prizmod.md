# Prizmod and companions

Use/right-click any Prizmod to open the same player-owned collection.

Open **Mods → Spectrobes Reforged → Config** for personal preferences. Rebind **R** (scan) and **G** (open Prizmod) under **Options → Controls → Key Binds**. G works with an equipped Prizmod or any Prizmod carried in your inventory or offhand; it does not grant free access without the item. Shortcuts do not fire while typing in chat or using another screen.


## Equip your Prizmod

**Optional integration:** [Curios API 9.5.1+1.21.1 for NeoForge](https://modrinth.com/mod/curios/version/yohfFbgD) adds the extra equipment slot. **Without Curios**, carry a Prizmod in your inventory or offhand and open it with **G** or right-click, as before. For the extra slot in multiplayer, install Curios on both server and clients. Unequip the item into normal inventory before uninstalling Curios.

Open your inventory and use the **Curios equipment button**. Place any of the sixteen Prizmod colors in the **Prizmod** slot, then close the inventory and press **G**. It uses no normal inventory or armor slot. Carrying one in your inventory/offhand and right-clicking still work.

Curios also defaults to G. With both actions on the same key, G opens equipment when you have no Prizmod, and opens your collection when you carry or equip one. The inventory button always opens equipment; both keys remain rebindable.

Equipment is saved by Curios. Death follows the server’s Curios settings and, by default, `keepInventory`. Your collection belongs to your player, not the item; unequipping or losing it does not erase Spectrobes. The accessory grants no armor points.

## Collection and controls

Storage shows **16 entries per page**, with previous/next buttons. Search by name, filter by element or crown, and sort by name or level. Click a card to select it; filters never rearrange the saved collection.

The detail panel shows stage, element, HP, attack, defense, level, XP, quality bonus, minerals fed and battles won. Use **Companion**, **Store**, **Team** or **Feed** to act on the selection. Feeding lists minerals in your inventory; click one to give exactly one item in Survival.

The companion slot accepts one living Child. Six team slots accept Adult/Evolved entries; the bundled roster currently contains Children. Stage rules are checked before any swap. Evolution is not available yet.

## Species index {#species-index}

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

Press **Index** at the top of the Prizmod to see every species, in number order. Species you have owned show their portrait, name and the three color variants, filled in for each color you have seen. Species you have not discovered yet appear as a silhouette named **???**. The header counts species and colors discovered.

The index is a history: trading a Spectrobe away keeps its entry. Awakening, receiving a trade and changing a color with Chroma all record new entries. Existing worlds fill the index from the Spectrobes you already own the first time the Prizmod updates.

## Quality and training

Excavation integrity gives **+1% at 70–84, +2% at 85–94, +3% at 95–100**, rounded down per base stat. A perfect excavation adds a permanent gold crown after the fossil and awakened Spectrobe name. Quality is saved separately from the crown; old entries without quality retain their existing stats.

Elemental minerals C/B/A/A+/S provide **10/20/40/60/100% base level progress** with matching affinity, half otherwise, before the level-efficiency curve. Power/Defense/Health now train stats only and no longer grant XP. Other existing mixed/stat minerals retain their existing behavior.

Mineral XP efficiency decreases smoothly between these balance points: **level 1 → 100%, 25 → 80%, 50 → 60%, 75 → 45%, 100 → 35%** of the base percentage. For example, a base 10% mineral grants about 6% at level 50 (rounded up to whole XP). If it crosses a level, the remaining portion uses the new level’s efficiency. Only mineral XP is reduced: stat effects and the one-mineral feeding counter are unchanged. Combat XP is unchanged. Level 100 remains the cap and grants no further XP.

Children gain XP through feeding. Completed raids grant one victory and up to 60 training XP to living Adult/Evolved in each participant’s team, reduced after that player dies; Children gain no battle XP. These saved counters prepare future evolution without enabling it.

## Companions and persistence

Select a living Child and press Companion. It follows you and assists scanning. During [vortex encounters](vortices.md) it stays safely stored, then returns. Training and collection data persist; Children are protected from damage. Switching companion refreshes its entity. Back up your world before updating.

The selected entry displays its animated 3D model and actual color beside the stats. Collection cards keep their small portraits.

## Evolution reference: Beyond the Portals

| Spectrobe | Minerals |
| --- | --- |
| Komainu | 5 |
| Inkana | 4 |
| Vilar | 7 |
| Segu | 4 |
| Spiko | 3 |
| Shakin | 4 |

Reference only; evolution remains unavailable.


## Crafting and colors

{{PRIZMOD_RECIPE}}

{{DYE_RECIPES}}

{{ITEM_CREDITS}}


Child companions cannot take combat or environmental damage, including arrows, fire, lava, falls, suffocation and drowning. Their saved PS remain protected too. Opening the Prizmod restores injured or zero-HP Children from older saves without changing their stats, training or medals. Adult/Evolved combat forms retain their damage rules. Children still return to storage during raids.


## Companion and team HUD

Equipping a Child shows a compact Prizmod panel in the upper-left corner, with portrait, medals, level and XP progress. Six numbered slots below reserve the existing combat team; assigned Adult/Evolved members show their portraits and HP bars. Empty slots do not unlock evolution or combat. The displayed Prizmod key follows your controls. The panel hides with F1, debug view, menus or spectator mode, and when no companion or team is assigned.


## Latest experimental builds

Medals have separate slots beside the 3D preview. Hover each icon to see how it was earned. Collection medals no longer overlap portraits.

### Minerals and discoveries — experimental playtest 14

Elemental minerals C/B/A/A+/S provide **10/20/40/60/100% base level progress** with matching affinity, half otherwise, before the level-efficiency curve. Power/Defense/Health now train stats only and no longer grant XP. Other existing mixed/stat minerals retain their existing behavior.

Seeds: ATK +1, DEF +1, HP +10; shared lifetime allowance of one seed per level, maximum 100, with species stat caps. Seeds give no XP and unused allowances accumulate. Evolve M satisfies minerals fed; Evolve L reaches the configured level; Evolve B satisfies battles. Missing or already-satisfied requirements consume nothing. Current Child definitions only have mineral requirements; L/B remain ready for future definitions. None initiates evolution.

## Trading between players {#trading}

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

Stay within 8 blocks with your Prizmods. Select **Trade**, choose a nearby player and send a request. The recipient opens their Prizmod, selects **Trade** and accepts. Requests expire after 30 seconds.

Each player chooses one Spectrobe from storage. Store an active companion or team member first if you want to trade it. Both players review species, variant, level, stats, quality and origin, select **Ready**, then **Confirm trade**. Changing either offer clears both readiness and confirmation states. Neither record moves until both players confirm.

Closing the Prizmod, moving out of range, dying, disconnecting or losing device access cancels the exchange without transferring anything. Accepted sessions expire after two minutes without actions. New awakenings record **Awakened by**, preserving the original player's name and identity through training and trading. Older specimens without this information show an unknown origin when traded.

After both players confirm, the Prizmod closes to show two energy trails travelling between them, using the incubator transfer particles. Nearby observers can also see the effect. The animation is cosmetic: both records have already exchanged before it begins.

While selecting a Spectrobe, **Back to offers** or **Esc** returns to the review without cancelling the trade or changing the existing offer. Selecting a specimen also returns to the offers. **Cancel trade** is a separate action.

## Child greetings {#child-greetings}

> **Coming in 0.9.0-beta:** what follows has been built but is not on CurseForge yet (the current download is 0.7.0-beta). See all [upcoming features](upcoming.md).

With living companion behavior enabled, two idle children near their owners may gently approach and look at each other for at most three seconds. They reuse available interest and happy animations, with sparse particles and no greeting sounds. Companions belonging to different players can also greet.

Each child waits 30–50 seconds before another encounter. Greetings yield to scanning, carried minerals, feeding, offered minerals and following either owner. They change no stats and consume no items; approaching uses safe routes.
