package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.BlowerItem;
import com.jvprz.spectrobesreforged.common.content.item.FluidFieldToolItem;
import com.jvprz.spectrobesreforged.common.feature.excavation.CarriedTools;
import com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationPuzzle;
import com.jvprz.spectrobesreforged.common.feature.trading.ExcavatorTrades;
import com.jvprz.spectrobesreforged.common.registry.ModBlocks;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The reworked field tools: trade-only advanced tools, the piton, blowers and vacuum. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class FieldToolUpgradeTests {

    private static ServerPlayer player(GameTestHelper h, String name, int x, int z) {
        var p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.setGameMode(GameType.SURVIVAL);
        var pos = h.absolutePos(new BlockPos(x, 2, z));
        p.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
        return p;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void advancedTableToolsNeedTheRealItemAndExcavatorsSellThem(GameTestHelper h) {
        var p = player(h, "Carrier", 4, 4);
        for (int tool : new int[] { ExcavationPuzzle.DRILL, ExcavationPuzzle.BLOWER, ExcavationPuzzle.RECOVERY, ExcavationPuzzle.PITON, ExcavationPuzzle.FIRE, ExcavationPuzzle.WATER })
            h.assertTrue(CarriedTools.available(p, tool), "Basic table tools are always lent: " + tool);
        for (int tool : new int[] { ExcavationPuzzle.BLOWER_S, ExcavationPuzzle.VACUUM, ExcavationPuzzle.GIGA, ExcavationPuzzle.BLAST })
            h.assertFalse(CarriedTools.available(p, tool), "Advanced table tools need the item: " + tool);
        p.getInventory().add(new ItemStack(ModItems.EXCAVATION_TOOLS.get("giga").get()));
        h.assertTrue(CarriedTools.available(p, ExcavationPuzzle.GIGA), "Carrying the Giga tool unlocks it at the table");
        h.assertFalse(CarriedTools.available(p, ExcavationPuzzle.BLAST), "Only the carried tool unlocks");

        var sold = new java.util.HashSet<String>();
        for (int level = 1; level <= 5; level++) {
            h.assertTrue(ExcavatorTrades.recipes(level).size() + ExcavatorTrades.tools(level).size() == 2, "Two offers per level: " + level);
            ExcavatorTrades.tools(level).forEach(t -> sold.add(t.tool()));
        }
        h.assertTrue(sold.equals(java.util.Set.of("blower_s", "vacuum", "giga", "blast")), "Every advanced tool is sold: " + sold);
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void pitonLeavesOresAroundTheStruckBlock(GameTestHelper h) {
        var p = player(h, "Piton", 12, 8);
        var piton = new ItemStack(ModItems.EXCAVATION_TOOLS.get("piton").get());
        p.setItemInHand(InteractionHand.MAIN_HAND, piton);
        // A wall in front of the player (facing south, +Z), with an ore beside the struck block.
        for (int x = 11; x <= 13; x++) for (int y = 2; y <= 4; y++) h.setBlock(x, y, 10, Blocks.STONE);
        h.setBlock(11, 3, 10, ModBlocks.CORONA_FOSSIL_ORE.get());
        var struck = h.absolutePos(new BlockPos(12, 3, 10));
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(struck));
        p.gameMode.destroyBlock(struck);
        h.assertBlockPresent(Blocks.AIR, 13, 3, 10);
        h.assertBlockPresent(ModBlocks.CORONA_FOSSIL_ORE.get(), 11, 3, 10);
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void blowersClearPlantsAndTheBlowerSMovesItems(GameTestHelper h) {
        for (int x = 2; x <= 21; x++) for (int z = 2; z <= 21; z++) {
            h.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
            for (int y = 2; y <= 5; y++) h.setBlock(x, y, z, Blocks.AIR);
        }
        var p = player(h, "Blower", 12, 6);
        var blower = new ItemStack(ModItems.EXCAVATION_TOOLS.get("blower").get());
        for (int z = 8; z <= 9; z++) h.setBlock(12, 2, z, Blocks.SHORT_GRASS);
        h.setBlock(12, 2, 14, Blocks.POPPY);
        BlowerItem.gust(h.getLevel(), p.getEyePosition(), new Vec3(0, -.25, 1).normalize(), false, p, blower);
        h.assertBlockPresent(Blocks.AIR, 12, 2, 8);
        h.assertBlockPresent(Blocks.POPPY, 12, 2, 14); // out of the basic blower's 5 blocks
        var item = new ItemEntity(h.getLevel(), p.getX(), p.getY() + .3, p.getZ() + 3, new ItemStack(Items.STICK));
        h.getLevel().addFreshEntity(item);
        BlowerItem.gust(h.getLevel(), p.getEyePosition(), new Vec3(0, -.2, 1).normalize(), true, p, new ItemStack(ModItems.EXCAVATION_TOOLS.get("blower_s").get()));
        h.assertTrue(item.getDeltaMovement().z > .3, "The Blower S pushes loose items");
        h.assertBlockPresent(Blocks.AIR, 12, 2, 14);
        item.discard();
        // From a dispenser there is no player: the gust must still work (it used to crash).
        h.setBlock(12, 2, 18, Blocks.SHORT_GRASS);
        var dispenser = Vec3.atCenterOf(h.absolutePos(new BlockPos(12, 2, 16)));
        BlowerItem.gust(h.getLevel(), dispenser, new Vec3(0, 0, 1), true, null, new ItemStack(ModItems.EXCAVATION_TOOLS.get("blower_s").get()));
        h.assertBlockPresent(Blocks.AIR, 12, 2, 18);
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 120)
    public static void aPoweredDispenserKeepsBlowingUntilTheSignalStops(GameTestHelper h) {
        var dispenserPos = new BlockPos(12, 2, 12);
        h.setBlock(dispenserPos, Blocks.DISPENSER.defaultBlockState().setValue(net.minecraft.world.level.block.DispenserBlock.FACING, net.minecraft.core.Direction.SOUTH));
        var dispenser = (net.minecraft.world.level.block.entity.DispenserBlockEntity) h.getBlockEntity(dispenserPos);
        dispenser.setItem(0, new ItemStack(ModItems.EXCAVATION_TOOLS.get("blower_s").get()));
        h.setBlock(12, 2, 11, Blocks.REDSTONE_BLOCK);
        int[] wornWhenOff = { -1 };
        h.runAfterDelay(40, () -> {
            int worn = dispenser.getItem(0).getDamageValue();
            h.assertTrue(worn >= 2 * 5, "Several gusts while powered, not just one: " + worn);
            h.setBlock(12, 2, 11, Blocks.AIR);
        });
        h.runAfterDelay(50, () -> wornWhenOff[0] = dispenser.getItem(0).getDamageValue());
        h.runAfterDelay(80, () -> {
            h.assertTrue(dispenser.getItem(0).getDamageValue() == wornWhenOff[0], "It stops once the signal is gone");
            h.succeed();
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 40)
    public static void dispenserGustsMoveItemsAtTheNozzleAndNudgePlayers(GameTestHelper h) {
        var nozzle = Vec3.atCenterOf(h.absolutePos(new BlockPos(12, 2, 12))).add(0, 0, .6);
        // An item lying right against the dispenser's face, slightly below the nozzle.
        var item = new ItemEntity(h.getLevel(), nozzle.x + .3, nozzle.y - .45, nozzle.z + .15, new ItemStack(Items.STICK));
        item.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(item);
        // The gust finds entities in the level, so this fake player is added to it for the test.
        var standing = player(h, "Nudged", 12, 15);
        standing.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(standing);
        var mob = net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());
        mob.moveTo(nozzle.x, nozzle.y - .5, nozzle.z + 3);
        h.getLevel().addFreshEntity(mob);
        BlowerItem.gust(h.getLevel(), nozzle, new Vec3(0, 0, 1), true, null, new ItemStack(ModItems.EXCAVATION_TOOLS.get("blower_s").get()));
        h.assertTrue(item.getDeltaMovement().z > .3, "An item at the nozzle is blown away: " + item.getDeltaMovement());
        double playerPush = standing.getDeltaMovement().z, mobPush = mob.getDeltaMovement().z;
        h.assertTrue(playerPush > .05 && playerPush < mobPush * .5, "Players are nudged, much less than mobs: " + playerPush + " vs " + mobPush);
        item.discard();
        mob.discard();
        standing.discard();
        h.succeed();
    }

    @GameTest(template = "raid_arena", timeoutTicks = 80)
    public static void anUntriggeredChargeCountsDownAndGoesOffAlone(GameTestHelper h) {
        var p = player(h, "Forgetful", 12, 6);
        var tool = new ItemStack(ModItems.EXCAVATION_TOOLS.get("blast").get());
        p.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var floor = h.absolutePos(new BlockPos(12, 1, 10));
        h.getLevel().setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
        var ctx = new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
            new net.minecraft.world.phys.BlockHitResult(floor.getCenter(), net.minecraft.core.Direction.UP, floor, false));
        ((com.jvprz.spectrobesreforged.common.content.item.ExtractionFieldToolItem) tool.getItem()).activate(ctx);
        var charge = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.PrimedTnt.class, new net.minecraft.world.phys.AABB(floor).inflate(2)).getFirst();
        h.runAfterDelay(20, () -> {
            h.assertTrue(charge.getFuse() < com.jvprz.spectrobesreforged.common.content.item.ExtractionFieldToolItem.CHARGE_TIMEOUT - 15, "The fuse keeps counting down: " + charge.getFuse());
            charge.setFuse(5); // as if almost all of its 30 seconds had passed
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(charge.isRemoved(), "Left alone, the charge goes off");
            h.succeed();
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 60)
    public static void vacuumSwallowsLavaAndDrawsItems(GameTestHelper h) {
        var p = player(h, "Vacuum", 12, 6);
        var vacuum = new ItemStack(ModItems.EXCAVATION_TOOLS.get("vacuum").get());
        p.setItemInHand(InteractionHand.MAIN_HAND, vacuum);
        h.setBlock(12, 1, 8, Blocks.STONE);
        h.setBlock(12, 2, 8, Blocks.LAVA);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(h.absolutePos(new BlockPos(12, 2, 8))));
        h.assertTrue(((FluidFieldToolItem) vacuum.getItem()).pulse(p, vacuum), "The vacuum absorbs a lava source");
        h.assertBlockPresent(Blocks.AIR, 12, 2, 8);
        var item = new ItemEntity(h.getLevel(), p.getX() + 4, p.getY() + .2, p.getZ(), new ItemStack(Items.STICK));
        item.setNoPickUpDelay();
        h.getLevel().addFreshEntity(item);
        p.startUsingItem(InteractionHand.MAIN_HAND);
        vacuum.getItem().onUseTick(h.getLevel(), p, vacuum, vacuum.getItem().getUseDuration(vacuum, p) - 2);
        h.assertTrue(item.getDeltaMovement().x < -.1, "Loose items are drawn towards the player");
        item.discard();
        h.succeed();
    }
}
