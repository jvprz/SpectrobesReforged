package com.jvprz.spectrobesreforged.common.gametest;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.entity.*;
import com.jvprz.spectrobesreforged.common.feature.incubator.menu.IncubatorMenu;
import com.jvprz.spectrobesreforged.common.registry.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class IncubatorAccessTests {
    private static ServerPlayer player(GameTestHelper h) {
        var p=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.randomUUID(),"IncubatorUser"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.setHealth(20);
        var pos=h.absolutePos(new BlockPos(2,2,3));p.setPos(pos.getX(),pos.getY(),pos.getZ());return p;
    }
    private static IncubatorBlockEntity incubator(GameTestHelper h) {
        h.setBlock(2,2,2,ModBlocks.INCUBATOR.get());
        return (IncubatorBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,2,2)));
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void openingReservesIncubatorBeforeStartingAndClosingIdleReleasesIt(GameTestHelper h) {
        var block=incubator(h);var a=player(h);var b=player(h);
        h.assertTrue(block.claim(a),"First opener reserves the incubator immediately");
        var menu=new IncubatorMenu(1,a.getInventory(),block,new net.minecraft.world.inventory.SimpleContainerData(7));a.containerMenu=menu;
        h.assertFalse(block.claim(b),"Another player cannot open an occupied idle incubator");
        block.setItem(0,new ItemStack(ModItems.KOMAINU_FOSSIL.get()));
        h.assertFalse(block.startAwakening(b),"A second player cannot start the reserved fossil");
        var other=new IncubatorMenu(2,b.getInventory(),block,new net.minecraft.world.inventory.SimpleContainerData(7));
        h.assertFalse(other.stillValid(b) ||other.getSlot(0).mayPickup(b),"Forged or stale menus cannot access the reserved slot");
        h.assertTrue(other.quickMoveStack(b,0).isEmpty(),"Shift-click cannot steal the fossil");
        menu.removed(a);a.containerMenu=a.inventoryMenu;
        h.assertTrue(block.claim(b),"Closing an idle menu frees the incubator");block.release(b);h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void awakeningKeepsItsOwnerAfterClosingAndSavingUntilItFinishesOrIsCancelled(GameTestHelper h) {
        var block=incubator(h);var a=player(h);var b=player(h);
        block.setItem(0,new ItemStack(ModItems.KOMAINU_FOSSIL.get()));
        h.assertTrue(block.startAwakening(a),"Owner starts awakening");block.release(a);
        h.assertFalse(block.claim(b),"Closing or losing the owner's menu does not expose a running awakening");
        var saved=block.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored=new IncubatorBlockEntity(block.getBlockPos(),block.getBlockState());
        restored.loadWithComponents(saved,h.getLevel().registryAccess());h.getLevel().setBlockEntity(restored);
        h.assertFalse(restored.claim(b),"A saved awakening still excludes another player");
        h.assertTrue(restored.claim(a),"Original owner can reopen after loading");
        var menu=new IncubatorMenu(3,a.getInventory(),restored,new net.minecraft.world.inventory.SimpleContainerData(7));
        h.assertTrue(menu.clickMenuButton(a,IncubatorMenu.STOP_BUTTON_ID),"Owner can cancel their own awakening");
        h.assertFalse(restored.claim(b),"Cancellation does not let others enter while owner is still using the menu");
        menu.removed(a);
        h.assertTrue(restored.claim(b),"Idle incubator becomes available when the owner leaves");restored.release(b);h.succeed();
    }
    private static void hopperChecks(GameTestHelper h,Container block,ItemStack specimen) {
        for(var face:Direction.values()) {
            var remainder=HopperBlockEntity.addItem(null,block,specimen.copy(),face);
            h.assertTrue(remainder.getCount()==1 &&block.isEmpty(),"Hoppers cannot insert on any face");
        }
        var remainder=HopperBlockEntity.addItem(null,block,specimen.copy(),null);
        h.assertTrue(remainder.getCount()==1 &&block.isEmpty(),"Non-sided automation cannot insert either");
        block.setItem(0,specimen.copy());
        h.setBlock(2,1,2,Blocks.HOPPER);
        var hopper=(HopperBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        h.assertFalse(HopperBlockEntity.suckInItems(h.getLevel(),hopper),"A real hopper below the idle table cannot pull the specimen");
        h.assertTrue(hopper.isEmpty() &&block.getItem(0).getCount()==1,"No item was lost or moved");
        h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void excavationTableNeverAcceptsOrReleasesItemsToHoppersEvenWhenUnclaimed(GameTestHelper h) {
        h.setBlock(2,2,2,ModBlocks.EXCAVATION_TABLE.get());
        var block=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,2,2)));
        hopperChecks(h,block,new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void incubatorNeverAcceptsOrReleasesItemsToHoppersEvenWhenIdle(GameTestHelper h) {
        hopperChecks(h,incubator(h),new ItemStack(ModItems.KOMAINU_FOSSIL.get()));
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void bothHalvesRespectTheIncubatorReservationWhenAnotherPlayerTriesToBreakThem(GameTestHelper h) {
        var block=incubator(h);var a=player(h);var b=player(h);
        var foot=block.getBlockPos();var footState=block.getBlockState();
        var head=foot.relative(footState.getValue(com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock.FACING).getCounterClockWise());
        h.getLevel().setBlock(head,footState.setValue(com.jvprz.spectrobesreforged.common.content.block.IncubatorBlock.PART,
                net.minecraft.world.level.block.state.properties.BedPart.HEAD),3);
        h.assertTrue(block.claim(a),"Owner reserves the complete incubator");
        for(var pos:java.util.List.of(foot,head)) {
            var event=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(h.getLevel(),pos,h.getLevel().getBlockState(pos),b);
            com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorProtection.breaking(event);
            h.assertTrue(event.isCanceled(),"Another player cannot bypass reservation by breaking either half");
        }
        block.release(a);
        var idle=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(h.getLevel(),head,h.getLevel().getBlockState(head),b);
        com.jvprz.spectrobesreforged.common.feature.incubator.logic.IncubatorProtection.breaking(idle);
        h.assertFalse(idle.isCanceled(),"An idle, unused incubator is not permanently protected");h.succeed();
    }

}
