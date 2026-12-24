package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Flying species drift a little above the ground, and glide down before a scan instead of dropping. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class CompanionHoverTests {

    private static double floor(GameTestHelper h) {
        for (int x = 2; x <= 21; x++) for (int z = 2; z <= 21; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
        return h.absolutePos(new BlockPos(0, 2, 0)).getY();
    }

    private static SpectrobeEntity spawn(GameTestHelper h, String species) {
        var mob = new SpectrobeEntity(ModEntities.SPECTROBE.get(), h.getLevel());
        mob.setSpeciesKey(species);
        var pos = h.absolutePos(new BlockPos(12, 2, 12));
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        mob.setNoAi(false);
        // The flight wave's phase comes from the UUID's low bits: pin it so the measured window always sees it move.
        var random = java.util.UUID.randomUUID();
        mob.setUUID(new java.util.UUID(random.getMostSignificantBits(), random.getLeastSignificantBits() & ~1023L));
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 260)
    public static void flyersDriftLowAndVaryTheirHeight(GameTestHelper h) {
        double ground = floor(h);
        var aoi = spawn(h, "aoi");
        var komainu = spawn(h, "komainu");
        double[] range = { Double.MAX_VALUE, -Double.MAX_VALUE };
        h.onEachTick(() -> {
            long t = h.getTick();
            if (t < 60) return;
            double above = aoi.getY() - ground;
            range[0] = Math.min(range[0], above);
            range[1] = Math.max(range[1], above);
            h.assertTrue(komainu.getY() - ground < .05, "Walkers stay on the ground");
            if (t == 240) {
                h.assertTrue(aoi.isHovering(), "Aoi flies");
                h.assertTrue(range[0] > .5 && range[1] < 2.3, "Aoi stays low: " + range[0] + " to " + range[1]);
                h.assertTrue(range[1] - range[0] > .2, "Aoi does not keep one fixed height: " + range[0] + " to " + range[1]);
                h.assertTrue(aoi.fallDistance == 0, "Hovering never builds up a fall");
                aoi.discard();
                komainu.discard();
                h.succeed();
            }
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 260)
    public static void scanGlidesDownThenStartsAndFlightResumesAfterwards(GameTestHelper h) {
        double ground = floor(h);
        var shakin = spawn(h, "shakin");
        double[] last = { Double.NaN };
        long[] landedAt = { -1 };
        h.onEachTick(() -> {
            long t = h.getTick();
            if (t == 80) {
                h.assertTrue(shakin.getY() - ground > .5, "Shakin is airborne before the scan");
                shakin.triggerRangePause(40);
                h.assertTrue(shakin.isLandingForScan() && !shakin.isRangePaused(), "The scan waits for the landing");
                last[0] = shakin.getY();
                return;
            }
            if (t > 80 && landedAt[0] < 0) {
                double drop = last[0] - shakin.getY();
                h.assertTrue(drop < .13, "A controlled glide, not a fall: " + drop + " in one tick");
                last[0] = shakin.getY();
                if (shakin.isRangePaused()) {
                    landedAt[0] = t;
                    h.assertTrue(shakin.getY() - ground < .1, "The scan starts on the ground");
                    h.assertTrue(t - 80 <= 52, "Landing takes at most a couple of seconds");
                }
                return;
            }
            if (landedAt[0] > 0 && t == landedAt[0] + 20)
                h.assertTrue(shakin.isRangePaused() && shakin.getY() - ground < .1, "It stays down while scanning");
            if (landedAt[0] > 0 && t == landedAt[0] + 100) {
                h.assertFalse(shakin.isRangePaused(), "The scan ended");
                h.assertTrue(shakin.getY() - ground > .5, "Flight resumes after the scan");
                shakin.discard();
                h.succeed();
            }
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 300)
    public static void aFlyingCompanionStillFollowsItsOwnerAcrossTheGround(GameTestHelper h) {
        double ground = floor(h);
        // A low wall across the arena: flying over a one-block step must not stop it.
        for (int z = 2; z <= 21; z++) h.setBlock(12, 2, z, Blocks.STONE);
        var owner = net.neoforged.neoforge.common.util.FakePlayerFactory.get(
            h.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "HoverOwner"));
        var target = h.absolutePos(new BlockPos(19, 2, 12));
        owner.moveTo(target.getX() + .5, target.getY(), target.getZ() + .5, 0, 0);
        owner.setOnGround(true);
        var aoi = new SpectrobeEntity(ModEntities.SPECTROBE.get(), h.getLevel()) {
            @Override
            public java.util.Optional<net.minecraft.world.entity.player.Player> getOwner() {
                return java.util.Optional.of(owner);
            }
        };
        aoi.setSpeciesKey("aoi");
        aoi.setOwner(owner);
        var start = h.absolutePos(new BlockPos(5, 2, 12));
        aoi.moveTo(start.getX() + .5, start.getY(), start.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(aoi);
        h.onEachTick(() -> {
            if (h.getTick() < 40) return;
            if (aoi.distanceTo(owner) < 4.5) {
                h.assertTrue(aoi.getY() - ground < 3.5, "It arrives flying low, not high in the air");
                aoi.discard();
                h.succeed();
            } else if (h.getTick() >= 280) {
                h.fail("A hovering Aoi never reached its owner (" + aoi.distanceTo(owner) + " blocks away, "
                    + (aoi.getY() - ground) + " above the floor)");
            }
        });
    }
}
