package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlVortexEntity;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexRules;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Real vortices: each live-vortex test runs in its own batch, because a vortex chases and pulls into its raid
 * any player nearby, including those of other tests.
 *
 * Covers: home band, caves, AFK, the dodgeable chase that gives up, and a family wave with a leader. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class VortexChaseTests {

    /** A survival player that vortices can see (it is in the level's player list). */
    private static ServerPlayer player(GameTestHelper h, BlockPos relative) {
        var p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "VortexTester"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "VortexConnection")).connection;
        var at = h.absolutePos(relative);
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(p);
        return p;
    }

    private static KrawlVortexEntity vortex(GameTestHelper h, BlockPos relative) {
        var vortex = ModEntities.KRAWL_VORTEX.get().create(h.getLevel());
        var at = h.absolutePos(relative);
        vortex.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(vortex);
        return vortex;
    }


    private static void needsDifficulty(GameTestHelper h) {
        h.assertTrue(h.getLevel().getDifficulty() != Difficulty.PEACEFUL, "Vortices need a non-peaceful test world");
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void homeBandHalvesDiscoveryAndIdlePlayersCountAsAfk(GameTestHelper h) {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "HomeBand"));
        var home = h.absolutePos(new BlockPos(1, 2, 1));
        player.moveTo(home.getX() + .5, home.getY(), home.getZ() + .5);
        h.assertTrue(VortexSafety.homeMultiplier(player) == 1, "Without a respawn point nothing changes");
        player.setRespawnPosition(Level.OVERWORLD, home, 0, true, false);
        h.assertTrue(VortexSafety.homeMultiplier(player) == VortexSafety.HOME_BAND_MULTIPLIER, "At home the chance is halved");
        player.moveTo(home.getX() + 100.5, home.getY(), home.getZ() + .5);
        h.assertTrue(VortexSafety.homeMultiplier(player) == VortexSafety.HOME_BAND_MULTIPLIER, "100 blocks away it is still halved");
        player.moveTo(home.getX() + 140.5, home.getY(), home.getZ() + .5);
        h.assertTrue(VortexSafety.homeMultiplier(player) == 1, "Past 128 blocks the full chance is back");
        player.setRespawnPosition(Level.NETHER, home, 0, true, false);
        player.moveTo(home.getX() + .5, home.getY(), home.getZ() + .5);
        h.assertTrue(VortexSafety.homeMultiplier(player) == 1, "A respawn point in another dimension does not count");

        player.resetLastActionTime();
        h.assertFalse(VortexSafety.afk(player), "A player who just acted is not AFK");
        h.assertFalse(VortexSafety.afk(VortexSafety.AFK_MILLIS), "Exactly a minute is not AFK yet");
        h.assertTrue(VortexSafety.afk(VortexSafety.AFK_MILLIS + 1), "Over a minute idle is AFK");
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void aSealedRoomCountsAsEnclosedButOpenGroundDoesNot(GameTestHelper h) {
        var player = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "CaveTester"));
        var at = h.absolutePos(new BlockPos(12, 2, 12));
        player.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5);
        h.runAfterDelay(2, () -> {
            h.assertFalse(VortexSafety.enclosed(player), "Open sky is not enclosed (sky light " +
                h.getLevel().getBrightness(net.minecraft.world.level.LightLayer.SKY, BlockPos.containing(player.getEyePosition())) + ")");
            // A stone room on the arena floor around the player, three blocks inside, with a roof.
            for (int x = 9; x <= 15; x++)
                for (int z = 9; z <= 15; z++)
                    for (int y = 2; y <= 5; y++) {
                        boolean shell = x == 9 || x == 15 || z == 9 || z == 15 || y == 5;
                        h.setBlock(new BlockPos(x, y, z), shell ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
                    }
            h.runAfterDelay(10, () -> {
                h.assertTrue(VortexSafety.enclosed(player), "A sealed room is enclosed (sky light " +
                    h.getLevel().getBrightness(net.minecraft.world.level.LightLayer.SKY, BlockPos.containing(player.getEyePosition())) + ")");
                h.succeed();
            });
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 120, batch = "vortex_chase")
    public static void aChasingVortexIsSlowerThanSprintingAndGivesUp(GameTestHelper h) {
        needsDifficulty(h);
        var player = player(h, new BlockPos(3, 2, 12));
        var vortex = vortex(h, new BlockPos(15, 2, 12));
        // Most of its 30 seconds of chasing are already spent.
        var tag = vortex.saveWithoutId(new CompoundTag());
        tag.putInt("ChaseTicks", VortexRules.CHASE_GIVE_UP_TICKS - 15);
        vortex.load(tag);
        double startX = vortex.getX();
        h.runAfterDelay(10, () -> {
            double moved = startX - vortex.getX();
            var now = vortex.saveWithoutId(new CompoundTag());
            h.assertTrue(!vortex.isRemoved() && moved > 1.0 && moved < 2.0,
                "In 10 ticks it moves about 1.75 blocks towards the player, slower than sprinting (moved " + moved +
                    " removed=" + vortex.isRemoved() + " chase=" + now.getInt("ChaseTicks") + " listed=" + h.getLevel().players().contains(player) +
                    " enclosed=" + VortexSafety.enclosed(player) + " safe=" + VortexSafety.inSafeZone(player, player.blockPosition()) +
                    " creative=" + player.isCreative() + " dist=" + Math.sqrt(player.distanceToSqr(vortex)) + " vy=" + vortex.getY() + " py=" + player.getY() + ")");
            h.runAfterDelay(15, () -> {
                h.assertTrue(vortex.isRemoved(), "After 30 seconds of chasing it gives up and dissipates");
                h.assertTrue(VortexEncounters.get(h.getLevel()).find(vortex.getUUID()) == null, "No raid was started");
                player.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100, batch = "vortex_wave")
    public static void touchingAVortexStartsAFamilyWaveLedByOneBiggerKrawl(GameTestHelper h) {
        needsDifficulty(h);
        var player = player(h, new BlockPos(12, 2, 12));
        var vortex = vortex(h, new BlockPos(12, 2, 12));
        h.runAfterDelay(4, () -> {
            var progress = VortexEncounters.get(h.getLevel()).find(vortex.getUUID());
            h.assertTrue(progress != null, "Touching the vortex starts a raid");
            var wave = h.getLevel().getEntitiesOfClass(KrawlEntity.class, player.getBoundingBox().inflate(16),
                k -> k.getPersistentData().hasUUID(KrawlVortexEntity.ENCOUNTER_TAG) &&
                    k.getPersistentData().getUUID(KrawlVortexEntity.ENCOUNTER_TAG).equals(vortex.getUUID()));
            h.assertTrue(wave.size() == 3, "Three Krawl per player (got " + wave.size() + ")");
            h.assertTrue(wave.stream().filter(KrawlEntity::isLeader).count() == 1, "Exactly one leader");
            h.assertTrue(wave.stream().map(k -> k.getDefinition().family()).distinct().count() == 1,
                "All from one family: " + wave.stream().map(k -> k.getDefinition().key()).toList());
            for (var mob : wave) {
                double distance = Math.sqrt(mob.distanceToSqr(player.getX(), mob.getY(), player.getZ()));
                h.assertTrue(distance >= 5, mob.getDefinition().key() + " emerges at least 5 blocks away (" + distance + ")");
                h.assertTrue(mob.holdingAttacks(), mob.getDefinition().key() + " still holds its attacks");
            }
            wave.forEach(KrawlEntity::discard);
            vortex.discard();
            player.discard();
            h.succeed();
        });
    }
}
