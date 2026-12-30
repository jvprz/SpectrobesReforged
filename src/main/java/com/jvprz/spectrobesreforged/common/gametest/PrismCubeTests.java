package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.config.Config;
import com.jvprz.spectrobesreforged.common.content.block.entity.PrismCubeBlockEntity;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeBonuses;
import com.jvprz.spectrobesreforged.common.feature.cube.CubeEvents;
import com.jvprz.spectrobesreforged.common.feature.cube.PrismCube;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanCooldown;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexSafety;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModEffects;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prism cubes as beacons: who gets the effect, dormant cubes, place-based auras and advancement cubes. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class PrismCubeTests {

    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        var p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "CubeTester"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "CubeConnection")).connection;
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        h.getLevel().addFreshEntity(p);
        return p;
    }

    private static PrismCubeBlockEntity place(GameTestHelper h, BlockPos relative, PrismCube cube) {
        h.setBlock(relative, ModBlocks.PRISM_CUBES.get(cube.id()).get().defaultBlockState());
        return (PrismCubeBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(relative));
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void aCubeReachesPlayersWithinSixteenBlocksOnly(GameTestHelper h) {
        var cubePos = new BlockPos(1, 2, 1);
        var cube = place(h, cubePos, PrismCube.KAPPA);
        var origin = h.absolutePos(cubePos);
        var near = player(h, origin.offset(6, 0, 0));
        var far = player(h, origin.offset(PrismCube.RADIUS + 8, 0, 0));
        PrismCubeBlockEntity.pulse(h.getLevel(), origin, cube);
        h.assertTrue(ModEffects.has(near, PrismCube.KAPPA), "A player six blocks away gets Kappa");
        h.assertFalse(ModEffects.has(far, PrismCube.KAPPA), "A player outside the radius does not");
        near.discard();
        far.discard();
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void dormantCubesGiveNothingAndHideFromChapterOne(GameTestHelper h) {
        var cubePos = new BlockPos(1, 2, 1);
        var cube = place(h, cubePos, PrismCube.DELTA);
        var p = player(h, h.absolutePos(cubePos).offset(2, 0, 0));
        PrismCubeBlockEntity.pulse(h.getLevel(), h.absolutePos(cubePos), cube);
        h.assertTrue(p.getActiveEffects().isEmpty(), "Delta is dormant");
        h.assertFalse(PrismCube.DELTA.obtainable() || PrismCube.ZETA.obtainable(), "Delta and Zeta are not handed out yet");
        h.assertTrue(java.util.Arrays.stream(PrismCube.values()).filter(PrismCube::obtainable).count() == 18, "Eighteen cubes in Chapter 1");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void upsilonMakesASafeZoneOnlyWhilePlaced(GameTestHelper h) {
        var cubePos = new BlockPos(1, 2, 1);
        var probe = h.absolutePos(cubePos).offset(10, 0, 0);
        place(h, cubePos, PrismCube.UPSILON);
        // A freshly placed block entity joins the level on the next tick.
        h.runAfterDelay(2, () -> {
            h.assertTrue(VortexSafety.inAnySafeZone(h.getLevel(), probe), "Inside an Upsilon area no vortex may appear");
            h.setBlock(cubePos, Blocks.AIR.defaultBlockState());
            h.assertFalse(VortexSafety.inAnySafeZone(h.getLevel(), probe), "Breaking the cube removes the safe zone");
            h.succeed();
        });
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void kappaShortensTheScannerRecharge(GameTestHelper h) {
        var p = player(h, h.absolutePos(new BlockPos(1, 2, 1)));
        CubeBonuses.refresh(p, PrismCube.KAPPA);
        h.assertTrue(ScanCooldown.begin(p), "The scan starts");
        h.assertTrue(ScanCooldown.duration(p) == Math.min(1200, Config.scanCooldownTicks() * 3 / 4), "Kappa shortens the recharge by a quarter");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void everyChapterOneCubeHasItsOwnAdvancement(GameTestHelper h) {
        var advancements = h.getLevel().getServer().getAdvancements();
        for (var cube : PrismCube.values()) {
            var holder = advancements.get(ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "cubes/" + cube.key()));
            h.assertTrue(cube.obtainable() == (holder != null), "Advancement for " + cube.key() + " exists only if obtainable");
            if (holder != null) h.assertTrue(holder.value().parent().isPresent(), cube.key() + " hangs from another advancement");
        }
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 100)
    public static void advancementCubesArriveOncePerPlayer(GameTestHelper h) {
        var p = player(h, h.absolutePos(new BlockPos(1, 2, 1)));
        var scan = ResourceLocation.fromNamespaceAndPath(SpectrobesReforged.MODID, "scan");
        var kappa = ModMineralLoot.LOOT.get(PrismCube.KAPPA.id()).get();
        CubeEvents.grant(p, scan);
        CubeEvents.grant(p, scan);
        h.assertTrue(p.getInventory().countItem(kappa) == 1, "The scan advancement gives one Kappa cube, once");
        p.discard();
        h.succeed();
    }
}
