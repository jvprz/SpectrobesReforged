package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.block.entity.ExcavationTableBlockEntity;
import com.jvprz.spectrobesreforged.common.content.item.RawFossilItem;
import com.jvprz.spectrobesreforged.common.feature.excavation.*;
import com.jvprz.spectrobesreforged.common.registry.*;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class ExcavationPermissionsTests {
    private static ServerPlayer player(GameTestHelper h) {
        var p=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.randomUUID(),"TableUser"));
        p.setHealth(20);var pos=h.absolutePos(new BlockPos(2,1,3));p.setPos(pos.getX(),pos.getY(),pos.getZ());return p;
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void firstOpeningReservesBeforeAnySpecimenAndOnlyThreeGuestsJoin(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);var b=player(h);var c=player(h);var d=player(h);var e=player(h);
        h.assertTrue(table.claim(a),"First opener reserves an empty table");
        h.assertFalse(table.claim(b),"Reservation is private before choosing");
        h.assertTrue(table.chooseAccess(a,true),"Leader can share");
        h.assertTrue(table.claim(b) &&table.claim(c) &&table.claim(d),"Three additional nearby players can join");
        h.assertFalse(table.claim(e),"Fifth player cannot join");
        table.release(b);h.assertTrue(table.claim(e),"A departing guest frees a place");
        for(var p:java.util.List.of(a,c,d,e))table.release(p);
        h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void guestCannotTakeOrShiftClickOwnersPieceAndOwnershipSurvivesSaving(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(pos);
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);
        var ownerMenu=new ExcavationMenu(1,a.getInventory(),table,table.dataFor(a));
        var guestMenu=new ExcavationMenu(2,b.getInventory(),table,table.dataFor(b));
        guestMenu.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        h.assertTrue(table.canTake(b,0),"Depositor owns the raw piece, even if they did not open the table");
        h.assertFalse(ownerMenu.getSlot(0).mayPickup(a),"Session leader cannot take a guest's specimen");
        h.assertTrue(ownerMenu.quickMoveStack(a,0).isEmpty(),"Shift-click cannot bypass ownership");
        h.assertFalse(table.canBreak(a),"Breaking the table cannot bypass item ownership");
        h.assertFalse(table.canTakeItem(new net.minecraft.world.SimpleContainer(1),0,table.getItem(0)),"Hoppers cannot steal a specimen");
        var saved=table.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored=new ExcavationTableBlockEntity(pos,table.getBlockState());
        restored.loadWithComponents(saved,h.getLevel().registryAccess());restored.setLevel(h.getLevel());
        h.assertTrue(saved.getUUID("InputOwner").equals(b.getUUID()),"Depositor is persisted");
        table.release(a);table.release(b);
        h.assertFalse(table.claim(a),"Other players cannot claim an unattended owned specimen");
        h.assertTrue(table.claim(b),"Owner can return after closing");table.release(b);h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void sharedSessionCanContinueWithTheNextPlayersPiece(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);
        var first=new ExcavationMenu(1,a.getInventory(),table,table.dataFor(a));
        var second=new ExcavationMenu(2,b.getInventory(),table,table.dataFor(b));
        first.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        table.removeItem(0,1);
        second.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_AURORA_FOSSIL.get()));
        h.assertTrue(table.canTake(b,0) &&!table.canTake(a,0),"Next piece belongs to its own depositor");
        h.assertTrue(table.canWork(a) &&table.canWork(b),"Both can keep working without reopening");
        h.assertTrue(table.chooseAccess(b,false)==false,"Guest cannot change session privacy");
        table.release(a);h.assertTrue((table.accessFlags(b)&2)!=0,"Remaining guest inherits session management");
        table.release(b);h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void onlyDepositorExtractsAndCollectsWhileIdleDepositorGetsNoExperience(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);
        var ownerMenu=new ExcavationMenu(1,a.getInventory(),table,table.dataFor(a));
        var guestMenu=new ExcavationMenu(2,b.getInventory(),table,table.dataFor(b));
        ownerMenu.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        table.work(b,15,15,ExcavationPuzzle.TAP);
        var raw=table.removeItem(0,1);
        var data=LegacyItemView.data(raw);
        var saved=data.getCompound("Excavation");var cells=saved.getByteArray("Cells");
        for(int i=0;i<cells.length;i++)cells[i]=(byte)(cells[i]&ExcavationPuzzle.FOSSIL);
        saved.putByteArray("Cells",cells);saved.putInt("Overburden",0);data.put("Excavation",saved);
        raw.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(data));
        ownerMenu.getSlot(0).setByPlayer(raw);
        h.assertFalse(table.extract(b),"A collaborator cannot extract another player's specimen");
        h.assertTrue(table.extract(a),"Depositor can extract the finished piece");
        h.assertFalse(table.extract(a),"Repeated extraction cannot duplicate the output");
        h.assertFalse(guestMenu.getSlot(1).mayPickup(b),"Output remains owned by the original depositor");
        h.assertTrue(guestMenu.quickMoveStack(b,1).isEmpty(),"Output shift-click is also protected");
        h.assertTrue(a.getData(ModAttachments.EXCAVATION.get()).xp()==0,"Extracting alone grants no XP without working");
        h.assertTrue(ownerMenu.getSlot(1).mayPickup(a),"Depositor can collect their fossil");
        table.release(a);table.release(b);h.succeed();
    }

    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void clientMenuAcceptsRawFossilsAfterPermissionSync(GameTestHelper h) {
        var p=player(h);
        var clientMenu=new ExcavationMenu(1,p.getInventory());
        var raw=new ItemStack(ModItems.RAW_CORONA_FOSSIL.get());
        h.assertFalse(clientMenu.getSlot(0).mayPlace(raw),"Input waits for the server permission snapshot");
        long revision=clientMenu.specimenRevision();
        clientMenu.setData(ExcavationTableBlockEntity.DATA_COUNT,8|16|32);
        h.assertTrue(clientMenu.getSlot(0).mayPlace(raw),"Raw fossils can be placed after synchronized input permission");
        h.assertTrue(clientMenu.specimenRevision()==revision,"Permission flags are not excavation cells");
        clientMenu.setData(ExcavationTableBlockEntity.DATA_COUNT,1|2);
        h.assertTrue(clientMenu.permissionPending(),"Multiplayer privacy choice reaches the screen");
        h.assertFalse(clientMenu.getSlot(0).mayPlace(raw),"Pending permission choice blocks input");
        clientMenu.setData(ExcavationTableBlockEntity.DATA_COUNT,8|16|32);
        h.assertTrue(clientMenu.getSlot(0).mayPlace(raw),"Choosing privacy enables the input again");
        h.succeed();
    }

}
