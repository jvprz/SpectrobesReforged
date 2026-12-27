# Settings and servers

Personal preferences only change your own game. World and server settings decide gameplay for everyone.

!!! glance "Where to find them"
    - **In game** Esc → Spectrobes
    - **Mod list** Mods → Spectrobes Reforged → Config
    - **Your file** `config/spectrobesreforged-client.toml`
    - **World file** `<world>/serverconfig/spectrobesreforged-server.toml`

## Personal preferences

| Setting | Default | Effect |
| --- | --- | --- |
| Vortex particles | High | Particle density of vortices |
| Effect volume | 100% | Volume of the mod's effects, scanner, awakening and Krawl sounds |
| Scanner volume | 100% | Scanner sounds only |
| Scanner feedback | Visual and sound | Show signals, play sounds, or both |
| Excavation explanations | On | Longer tool descriptions in the excavation table |
| Reduced interface motion | Off | Less moving decoration in the excavation table and Prizmod |
| Medals beside names | On | Show medal badges next to Spectrobe names |
| Awakening input | Game sounds | Drive the incubator with game sounds or your microphone, with device and sensitivity options |

## Companion HUD

Open **Esc → Spectrobes → Configure HUD**. Drag the preview to move it, scroll or use − / + to resize it (50–150%, default 85%), switch the team slots between a row and a column, or reset it. These settings are saved on your computer.

## Server settings {#server-settings}

In singleplayer your world is its own server. On a dedicated server, edit the world's file and restart.

| Setting | Default | Effect |
| --- | --- | --- |
| Natural vortices | On | Vortices appear on their own. Summoned vortices always work. |
| Discovery interval | 60 s | Time between discovery checks |
| Attempt chance | 0.5 | Chance that a check tries to place a vortex |
| Personal cooldown | 5 min | Quiet time after finding a vortex or finishing a raid |
| Vortex speed | 3.5 blocks/s | How fast vortices chase |
| Vortex limit | 32 | Most loaded vortices per dimension |
| `safeRadius` | 48 | No vortices within this distance of a respawn point. 0 turns it off. |
| `dayDiscoveryMultiplier` | 0.5 | Daytime discovery chance. 1 keeps it the same as at night. |
| `scanCooldownSeconds` | 8 | Scanner recharge time, 0–60 seconds |
| `livingCompanions` | On | Companion life: greetings, detours and reactions |
| `fetchMinerals` | On | Companions pick up nearby minerals and bring them to you |
| `mineralPatienceSeconds` | 30 | How long a companion waits before eating a mineral it carries |

## Multiplayer

- The server and every player must run the **same mod version**, with Minecraft 1.21.1, NeoForge, GeckoLib and Java 21.
- Install **Curios** on both sides if you want the Prizmod slot.
- The server checks every Prizmod action, trade, feeding and scan, so players cannot act on each other's Spectrobes.
- Species and Krawl data sync when you join and after `/reload`.
