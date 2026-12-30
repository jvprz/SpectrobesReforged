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
        h.assertFalse(table.claim(b),"A table starts private");
        h.assertTrue(table.chooseAccess(a,true),"Leader can open the room");
        h.assertTrue(table.claim(b) &&table.claim(c) &&table.claim(d),"Three more players can ask to join");
        h.assertFalse(table.canWork(b),"A request cannot work until it is accepted");
        h.assertFalse(table.accept(b,c.getUUID()),"Only the leader accepts");
        h.assertTrue(table.accept(a,b.getUUID()) &&table.accept(a,c.getUUID()),"Leader accepts requests");
        h.assertTrue(table.canWork(b),"An accepted guest can work");
        h.assertFalse(table.claim(e),"Fifth player cannot join");
        h.assertTrue(table.dismiss(a,d.getUUID()),"Leader can turn a request down");
        h.assertTrue(table.claim(e),"A freed place takes a new request");
        h.assertTrue(table.dismiss(a,b.getUUID()) &&!table.canWork(b),"Leader can expel a guest");
        h.assertTrue(table.chooseAccess(a,false) &&!table.canWork(c),"Closing the room sends every guest away");
        h.assertFalse(table.claim(b),"A closed room turns players away");
        table.release(a);
        h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void guestCannotTakeOrShiftClickOwnersPieceAndOwnershipSurvivesSaving(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var pos=h.absolutePos(new BlockPos(2,1,2));
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(pos);
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);table.accept(a,b.getUUID());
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
        h.assertTrue(table.getItem(0).isEmpty(),"Closing the table hands the owner's piece back");
        h.assertTrue(b.getInventory().items.stream().anyMatch(s->s.is(ModItems.RAW_CORONA_FOSSIL.get()))
            ||!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(3),e->e.getItem().is(ModItems.RAW_CORONA_FOSSIL.get())).isEmpty(),
            "The piece reaches its owner, or drops at the table");
        h.succeed();
    }
    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void sharedSessionCanContinueWithTheNextPlayersPiece(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);table.accept(a,b.getUUID());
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
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);table.accept(a,b.getUUID());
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
    public static void onlyTheLeaderUsesBlastAndGigaAndExpelledPiecesGoBack(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);var b=player(h);table.claim(a);table.chooseAccess(a,true);table.claim(b);table.accept(a,b.getUUID());
        h.assertTrue(table.toolAllowed(a,ExcavationPuzzle.BLAST) &&table.toolAllowed(a,ExcavationPuzzle.GIGA),"Leader may use blast and Giga");
        h.assertFalse(table.toolAllowed(b,ExcavationPuzzle.BLAST) ||table.toolAllowed(b,ExcavationPuzzle.GIGA),"Guests may not");
        h.assertTrue(table.toolAllowed(b,ExcavationPuzzle.DRILL),"Guests keep the other tools");
        var guestMenu=new ExcavationMenu(2,b.getInventory(),table,table.dataFor(b));
        guestMenu.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        h.assertTrue(table.dismiss(a,b.getUUID()),"Leader expels the guest");
        h.assertTrue(table.getItem(0).isEmpty(),"The guest's piece leaves the table");
        // Fake players are not in the level's player list, so the piece drops at the table instead of reaching them.
        boolean returned=b.getInventory().items.stream().anyMatch(s->s.is(ModItems.RAW_CORONA_FOSSIL.get()))
            ||!h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(h.absolutePos(new BlockPos(2,1,2))).inflate(3),
                e->e.getItem().is(ModItems.RAW_CORONA_FOSSIL.get())).isEmpty();
        h.assertTrue(returned,"and goes back to them, or drops at the table");
        table.release(a);h.succeed();
    }

    @GameTest(template="server_smoke",timeoutTicks=100)
    public static void leavingAnUnfinishedDigReturnsItRawOrBreaksItIfDamaged(GameTestHelper h) {
        h.setBlock(2,1,2,ModBlocks.EXCAVATION_TABLE.get());
        var table=(ExcavationTableBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(2,1,2)));
        var a=player(h);table.claim(a);
        var menu=new ExcavationMenu(1,a.getInventory(),table,table.dataFor(a));
        menu.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        h.assertTrue(table.start(a),"Excavar starts the dig");
        table.work(a,15,15,ExcavationPuzzle.TAP);
        table.release(a);
        h.assertTrue(table.getItem(0).isEmpty(),"Leaving empties the table");
        var back=a.getInventory().items.stream().filter(s->s.is(ModItems.RAW_CORONA_FOSSIL.get())).findFirst();
        h.assertTrue(back.isPresent(),"An undamaged piece comes back");
        h.assertTrue(!back.get().has(ModComponents.EXCAVATION_BOARD.get()),"It comes back raw, without dig progress");
        a.getInventory().clearContent();
        table.claim(a);
        menu=new ExcavationMenu(2,a.getInventory(),table,table.dataFor(a));
        menu.getSlot(0).setByPlayer(new ItemStack(ModItems.RAW_CORONA_FOSSIL.get()));
        table.start(a);
        var raw=table.getItem(0);table.flush();
        var data=raw.get(ModComponents.EXCAVATION_BOARD.get()).copy();data.putInt("Integrity",80);data.putInt("Strokes",3);
        table.removeItem(0,1);raw.set(ModComponents.EXCAVATION_BOARD.get(),data);menu.getSlot(0).setByPlayer(raw);
        table.release(a);
        h.assertTrue(table.getItem(0).isEmpty() &&a.getInventory().items.stream().noneMatch(s->s.is(ModItems.RAW_CORONA_FOSSIL.get())),
            "A damaged piece breaks when its owner leaves");
        h.succeed();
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
        clientMenu.setData(ExcavationTableBlockEntity.DATA_COUNT,256);
        h.assertTrue(clientMenu.waiting(),"A pending join request reaches the screen");
        h.assertFalse(clientMenu.getSlot(0).mayPlace(raw),"A waiting player cannot place a piece");
        clientMenu.setData(ExcavationTableBlockEntity.DATA_COUNT,8|16|32);
        h.assertTrue(clientMenu.getSlot(0).mayPlace(raw),"Being accepted enables the input again");
        h.succeed();
    }

}
