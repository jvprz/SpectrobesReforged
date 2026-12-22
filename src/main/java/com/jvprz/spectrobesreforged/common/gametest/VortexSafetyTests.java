package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Vortices leave a player's home alone and are rarer by day. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class VortexSafetyTests {

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void respawnPointIsASafeZone(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SafeHome"));
        var home = helper.absolutePos(new BlockPos(1, 1, 1));
        int radius = Config.safeRadius();
        helper.assertTrue(radius > 0, "The safe zone is enabled by default");
        helper.assertFalse(VortexSafety.inSafeZone(player, home), "Without a respawn point there is no safe zone");

        player.setRespawnPosition(Level.OVERWORLD, home, 0, true, false);
        helper.assertTrue(VortexSafety.inSafeZone(player, home), "The respawn point itself is safe");
        helper.assertTrue(VortexSafety.inSafeZone(player, home.east(radius)), "The edge of the radius is safe");
        helper.assertFalse(VortexSafety.inSafeZone(player, home.east(radius + 1)), "Beyond the radius is not safe");

        player.setRespawnPosition(Level.NETHER, home, 0, true, false);
        helper.assertFalse(VortexSafety.inSafeZone(player, home), "A respawn point in another dimension does not protect here");
        helper.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void discoveryIsRarerByDay(GameTestHelper helper) {
        var level = helper.getLevel();
        double full = Config.discoveryChance(), chance = VortexSafety.discoveryChance(level);
        if (level.isDay() && !level.isThundering())
            helper.assertTrue(chance == full * Config.dayDiscoveryMultiplier(), "Daytime uses the day multiplier");
        else helper.assertTrue(chance == full, "Night and thunderstorms keep the full chance");
        helper.assertTrue(Config.dayDiscoveryMultiplier() < 1, "Days are calmer than nights by default");
        helper.succeed();
    }
}
