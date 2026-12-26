# Troubleshooting

Quick answers to the most common problems. If yours is not here, [report it](#report-an-issue).

## The game will not start

Check Minecraft **1.21.1**, a recent **NeoForge**, **Java 21** and the **NeoForge 1.21.1** build of **GeckoLib**. Remove duplicate versions of the mod, and try a clean instance before blaming another mod.

## I cannot join a server

The server and your game must use exactly the same version of Spectrobes Reforged.

## The incubator has no power

It needs a redstone signal on either half, not fuel or energy cables. Both halves must be intact and the area loaded. See [Awaken](awakening.md#if-it-does-not-work).

## My companion is missing

!!! steps ""
    1. Open the Prizmod and check that a Child is in the companion slot.
    2. Wait a few seconds: a missing companion is brought back automatically.
    3. Move it to storage and back to refresh it.

Do not use `/spectrobes give` to recover it: that creates a new entry instead.

## The scanner does nothing

Check that **R** is bound to **Scan** and not to another mod, that your companion is out, and that you are near it. It may also still be recharging: the HUD shows the seconds left. See [scanning](fossils.md#scanning).

## A mineral has no effect

It must be used on your own companion. Its stats may already be at the species maximum, or the level already reached. Diamond has no effect yet.

## "Ready to evolve" but nothing happens

Evolution is not playable yet. The progress shown only compares minerals, level and battles with the future requirements.

## Report an issue {#report-an-issue}

Post in **#bug-reports** on [Discord](https://discord.gg/zCSxWk4CtJ) or open a [GitHub issue](https://github.com/jvprz/SpectrobesReforged/issues) with:

- Mod, Minecraft, NeoForge and GeckoLib versions.
- Singleplayer or server, and any other mods or datapacks.
- The exact steps, what you expected and what happened.
- Screenshots and the relevant part of `latest.log` or the crash report.

!!! warning "Before sharing a log"
    Remove personal information, server addresses, tokens and webhook URLs.
