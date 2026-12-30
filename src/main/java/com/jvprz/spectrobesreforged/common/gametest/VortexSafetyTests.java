package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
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

/** Vortices leave a player's home alone, are rarer by day and near campfires, and give players time to react. */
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

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void campfiresCalmAndSoulCampfiresAttractVortices(GameTestHelper helper) {
        var none = new VortexSafety.Fires(false, false);
        helper.assertTrue(VortexSafety.chance(0.5, false, 0.5, none, 1) == 0.5, "Night keeps the full chance");
        helper.assertTrue(VortexSafety.chance(0.5, true, 0.5, none, 1) == 0.25, "Day halves it");
        helper.assertTrue(VortexSafety.chance(0.5, false, 0.5, new VortexSafety.Fires(true, false), 1) == 0.125, "A campfire cuts it by 75%");
        helper.assertTrue(VortexSafety.chance(0.2, true, 0.5, new VortexSafety.Fires(false, true), 1) - 0.6 < 1e-9, "A soul campfire triples it and ignores the day");
        helper.assertTrue(VortexSafety.chance(0.5, false, 0.5, new VortexSafety.Fires(true, true), 1) == 0.5, "Both kinds cancel out");
        helper.assertTrue(VortexSafety.chance(0.5, false, 0.5, none, VortexSafety.HOME_BAND_MULTIPLIER) == 0.25, "Near home it is halved");
        helper.assertTrue(VortexSafety.chance(0.9, false, 0.5, new VortexSafety.Fires(false, true), 1) == 1, "Never above certain");

        var center = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.assertFalse(VortexSafety.fires(helper.getLevel(), center).campfire(), "No campfire yet");
        helper.setBlock(new BlockPos(1, 2, 1), net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState()
            .setValue(net.minecraft.world.level.block.CampfireBlock.LIT, false));
        helper.assertFalse(VortexSafety.fires(helper.getLevel(), center).campfire(), "An unlit campfire does nothing");
        helper.setBlock(new BlockPos(1, 2, 1), net.minecraft.world.level.block.Blocks.CAMPFIRE.defaultBlockState());
        helper.assertTrue(VortexSafety.fires(helper.getLevel(), center).calming(), "A lit campfire calms vortices");
        helper.setBlock(new BlockPos(2, 2, 1), net.minecraft.world.level.block.Blocks.SOUL_CAMPFIRE.defaultBlockState());
        var both = VortexSafety.fires(helper.getLevel(), center);
        helper.assertTrue(both.campfire() && both.soul() && !both.attracting() && !both.calming(), "Both lit: they cancel out");
        helper.setBlock(new BlockPos(1, 2, 1), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        helper.assertTrue(VortexSafety.fires(helper.getLevel(), center).attracting(), "Only a soul campfire: vortices are attracted");
        helper.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void emergingKrawlHoldTheirAttacks(GameTestHelper helper) {
        var level = helper.getLevel();
        var mob = KrawlFactory.create(level,
            KrawlRegistry.getByKey("blova"));
        var pos = helper.absolutePos(new BlockPos(1, 2, 1));
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        level.addFreshEntity(mob);
        var pig = net.minecraft.world.entity.EntityType.PIG.create(level);
        pig.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + .5, 0, 0);
        level.addFreshEntity(pig);
        mob.holdAttacks(KrawlEntity.EMERGE_TICKS);
        mob.startDelayedAttack(pig);
        helper.assertFalse(mob.isAttackingAnimation(), "No attack while emerging");
        helper.runAfterDelay(KrawlEntity.EMERGE_TICKS + 2, () -> {
            helper.assertFalse(mob.holdingAttacks(), "The hold wears off");
            mob.startDelayedAttack(pig);
            helper.assertTrue(mob.isAttackingAnimation(), "Then it attacks normally");
            helper.succeed();
        });
    }
}
