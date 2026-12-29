package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock;
import com.jvprz.spectrobesreforged.common.content.block.entity.IncubatorBlockEntity;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Placing the two-block incubator and what may hang on it. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class IncubatorPlacementTests {

    /** A player standing south of (2,?,2) looking north, so the incubator's left is west (-x). */
    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "IncubatorPlacer"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(2, 2, 4)));
        p.moveTo(at.x, at.y, at.z, 180, 0);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.INCUBATOR.get()));
        return p;
    }

    /** Right-clicks the top of a stone floor under (x,2,z). */
    private static void place(GameTestHelper h, ServerPlayer p, int x, int z) {
        for (int dx = 0; dx <= 4; dx++) for (int dz = 0; dz <= 4; dz++) h.setBlock(dx, 1, dz, Blocks.STONE);
        BlockPos floor = h.absolutePos(new BlockPos(x, 1, z));
        var hit = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void slidesRightWhenTheLeftIsBlocked(GameTestHelper h) {
        h.setBlock(1, 2, 2, Blocks.STONE);
        place(h, player(h), 2, 2);
        h.assertBlockProperty(new BlockPos(2, 2, 2), IncubatorBlock.PART, BedPart.HEAD);
        h.assertBlockProperty(new BlockPos(3, 2, 2), IncubatorBlock.PART, BedPart.FOOT);
        h.assertTrue(h.getBlockEntity(new BlockPos(3, 2, 2)) instanceof IncubatorBlockEntity, "The foot keeps the block entity");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void needsTheSpaceAboveFree(GameTestHelper h) {
        h.setBlock(2, 3, 2, Blocks.STONE);
        h.setBlock(3, 3, 2, Blocks.STONE);
        place(h, player(h), 2, 2);
        h.assertBlockNotPresent(ModBlocks.INCUBATOR.get(), new BlockPos(2, 2, 2));
        h.assertBlockNotPresent(ModBlocks.INCUBATOR.get(), new BlockPos(1, 2, 2));
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void buttonsHangOnTheSidesAndBackButNotTheFront(GameTestHelper h) {
        place(h, player(h), 2, 2);
        h.assertBlockProperty(new BlockPos(2, 2, 2), IncubatorBlock.PART, BedPart.FOOT);
        var level = h.getLevel();
        BlockPos foot = h.absolutePos(new BlockPos(2, 2, 2));
        var state = level.getBlockState(foot);
        // Facing north: the front screen looks south at the player, the back is north and the foot's free side is east.
        h.assertFalse(state.isFaceSturdy(level, foot, Direction.SOUTH), "Nothing hangs on the front");
        h.assertFalse(state.isFaceSturdy(level, foot, Direction.UP), "Nothing hangs on the top");
        h.assertTrue(state.isFaceSturdy(level, foot, Direction.NORTH), "Buttons hang on the back");
        h.assertTrue(state.isFaceSturdy(level, foot, Direction.EAST), "Buttons hang on the side");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void aBlockPlacedOnTopGoesOneHigherLikeOnASlab(GameTestHelper h) {
        ServerPlayer p = player(h);
        place(h, p, 2, 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.DIRT));
        p.setShiftKeyDown(true);
        BlockPos top = h.absolutePos(new BlockPos(2, 2, 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(top).add(0, 0.5, 0), Direction.UP, top, false);
        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 3, 2));
        h.assertBlockPresent(Blocks.DIRT, new BlockPos(2, 4, 2));
        h.succeed();
    }
}
