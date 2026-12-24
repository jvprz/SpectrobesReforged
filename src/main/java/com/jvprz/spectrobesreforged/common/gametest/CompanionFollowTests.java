package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionBaseGoals;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.ai.CompanionPlacement;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.mojang.authlib.GameProfile;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The child follows its owner up and down without dropping into the air or teleport-falling in a loop. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class CompanionFollowTests {

    private static void floor(GameTestHelper h) {
        for (int x = 2; x <= 21; x++) for (int z = 2; z <= 21; z++) {
            h.setBlock(x, 1, z, Blocks.STONE);
            for (int y = 2; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
    }

    private static ServerPlayer owner(GameTestHelper h, double x, double y, double z) {
        var p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "FollowOwner"));
        p.setGameMode(GameType.SURVIVAL);
        var pos = h.absoluteVec(new net.minecraft.world.phys.Vec3(x, y, z));
        p.moveTo(pos.x, pos.y, pos.z, 0, 0);
        p.setOnGround(true);
        p.getAbilities().flying = false;
        return p;
    }

    private static SpectrobeEntity child(GameTestHelper h, ServerPlayer owner, int x, int z) {
        var mob = new SpectrobeEntity(ModEntities.SPECTROBE.get(), h.getLevel()) {
            @Override
            public Optional<Player> getOwner() {
                return Optional.of(owner);
            }
        };
        mob.setSpeciesKey("komainu");
        mob.setOwner(owner);
        var pos = h.absolutePos(new BlockPos(x, 2, z));
        mob.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        mob.setOnGround(true);
        h.getLevel().addFreshEntity(mob);
        return mob;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void neverTeleportsIntoTheAirBesideAFlyingOwner(GameTestHelper h) {
        floor(h);
        var owner = owner(h, 12.5, 32, 12.5);
        owner.getAbilities().flying = true;
        owner.setOnGround(false);
        var mob = child(h, owner, 6, 6);
        double startY = mob.getY();
        h.assertFalse(CompanionPlacement.teleportNear(mob, owner), "No landing spot beside a flying owner");

        var goal = new CompanionBaseGoals.FollowOwnerSide(mob, 1.2);
        h.assertTrue(goal.canUse(), "The child wants to follow its far owner");
        goal.start();
        for (int i = 0; i < 120; i++) goal.tick();
        h.assertTrue(Math.abs(mob.getY() - startY) < .01, "The child stays on the ground instead of teleport-falling");
        h.assertTrue(mob.fallDistance == 0, "No fall started");

        // Once the owner lands on the ground beside the arena floor, the next attempt brings the child over.
        owner.getAbilities().flying = false;
        var landing = h.absoluteVec(new net.minecraft.world.phys.Vec3(20.5, 2, 20.5));
        owner.moveTo(landing.x, landing.y, landing.z, 0, 0);
        owner.setOnGround(true);
        h.assertTrue(CompanionPlacement.teleportNear(mob, owner), "A grounded owner can receive the child");
        h.assertTrue(Math.abs(mob.getY() - owner.getY()) <= 2, "The child lands at the owner's height");
        h.assertTrue(mob.distanceTo(owner) < 5, "The child lands beside the owner");
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void joinsAnOwnerStandingOnAnUnreachableLedge(GameTestHelper h) {
        floor(h);
        // A floating 3x3 ledge four blocks above the floor, with no way up.
        for (int x = 11; x <= 13; x++) for (int z = 11; z <= 13; z++) h.setBlock(x, 5, z, Blocks.STONE);
        var owner = owner(h, 12.5, 6, 12.5);
        var mob = child(h, owner, 7, 12);
        var goal = new CompanionBaseGoals.FollowOwnerSide(mob, 1.2);
        h.assertTrue(goal.canUse(), "The child wants to reach its owner");
        goal.start();
        for (int i = 0; i < 90 && mob.getY() < owner.getY() - 1; i++) goal.tick();
        h.assertTrue(Math.abs(mob.getY() - owner.getY()) < .01, "After failing to path up, the child joins the owner on the ledge");
        var feet = mob.blockPosition();
        h.assertTrue(h.getLevel().getBlockState(feet.below()).is(Blocks.STONE), "It stands on the ledge, not in the air");
        mob.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void landingSkipsHazardsAndWalls(GameTestHelper h) {
        floor(h);
        var owner = owner(h, 12.5, 2, 12.5);
        // A ring of lava right around the owner and a wall to the east: neither the lava, the tiles touching
        // it (Minecraft marks them dangerous) nor the wall are valid landings.
        for (int x = 11; x <= 13; x++) for (int z = 11; z <= 13; z++) if (x != 12 || z != 12) h.setBlock(x, 1, z, Blocks.LAVA);
        for (int z = 8; z <= 16; z++) for (int y = 2; y <= 4; y++) h.setBlock(15, y, z, Blocks.STONE);
        var mob = child(h, owner, 4, 4);
        h.assertTrue(CompanionPlacement.teleportNear(mob, owner), "A safe tile three blocks out is enough");
        var feet = mob.blockPosition();
        var centre = h.absolutePos(new BlockPos(12, 2, 12));
        int ring = Math.max(Math.abs(feet.getX() - centre.getX()), Math.abs(feet.getZ() - centre.getZ()));
        var level = h.getLevel();
        h.assertTrue(ring == 3 && feet.getY() == centre.getY(), "It lands three blocks out, clear of the lava: " + feet);
        h.assertTrue(level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir(), "Not inside the wall");
        h.assertTrue(level.getBlockState(feet.below()).is(Blocks.STONE), "On solid stone");
        mob.discard();
        h.succeed();
    }
}
