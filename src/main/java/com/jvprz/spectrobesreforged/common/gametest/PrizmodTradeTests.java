package com.jvprz.spectrobesreforged.common.gametest;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.*;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades;
import com.jvprz.spectrobesreforged.common.registry.*;
import com.jvprz.spectrobesreforged.common.network.C2SPrizmodTrade;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class PrizmodTradeTests {
    private static ServerPlayer player(GameTestHelper h) {
        var p=FakePlayerFactory.get(h.getLevel(),new GameProfile(UUID.randomUUID(),"Trader"));
        p.setGameMode(GameType.SURVIVAL);p.setHealth(20);
        var pos=h.absolutePos(new BlockPos(10,2,10));p.setPos(pos.getX(),pos.getY(),pos.getZ());
        p.getInventory().setItem(0,new ItemStack(ModItems.WHITE_PRIZMOD.get()));
        p.containerMenu=new PrizmodMenu(1,p.getInventory());return p;
    }
    private static SpectrobeEntry entry(ServerPlayer p,String species) {
        var e=new SpectrobeEntry(UUID.randomUUID(),species,0,"CHILD",1,120,120,65,55,0,0,0,0);
        e=e.withProgress(e.progress().withAwakener(p.getUUID(),p.getGameProfile().getName()));
        p.getData(ModAttachments.PRIZMOD.get()).addToBox(e);return e;
    }
    private static void action(ServerPlayer p,int action,UUID session,int revision,UUID entry) {
        PrizmodTrades.handle(p,new C2SPrizmodTrade(action,C2SPrizmodTrade.NONE,session,revision,entry));
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void serverTradeNeedsConsentAndBothConfirmationsAndPreservesOriginalAwakener(GameTestHelper h) {
        var a=player(h);var b=player(h);var first=entry(a,"komainu");var second=entry(b,"spiko");
        var session=PrizmodTrades.invite(a,b).orElseThrow();
        h.assertFalse(PrizmodTrades.isTrading(a),"Invitation alone does not lock the collection");
        action(b,C2SPrizmodTrade.ACCEPT,session,0,C2SPrizmodTrade.NONE);
        h.assertTrue(PrizmodTrades.isTrading(a) &&PrizmodTrades.isTrading(b),"Both accepted collections are locked");
        action(a,C2SPrizmodTrade.OFFER,session,0,first.id());action(b,C2SPrizmodTrade.OFFER,session,1,second.id());
        action(a,C2SPrizmodTrade.CONFIRM,session,2,C2SPrizmodTrade.NONE);
        h.assertTrue(a.getData(ModAttachments.PRIZMOD.get()).hasInBox(first.id()),"Cannot confirm before both are ready");
        action(a,C2SPrizmodTrade.READY,session,2,C2SPrizmodTrade.NONE);action(b,C2SPrizmodTrade.READY,session,2,C2SPrizmodTrade.NONE);
        action(a,C2SPrizmodTrade.CONFIRM,session,2,C2SPrizmodTrade.NONE);
        h.assertTrue(a.getData(ModAttachments.PRIZMOD.get()).hasInBox(first.id()),"One confirmation cannot move either record");
        action(b,C2SPrizmodTrade.CONFIRM,session,2,C2SPrizmodTrade.NONE);
        h.assertTrue(a.getData(ModAttachments.PRIZMOD.get()).hasInBox(second.id()) &&b.getData(ModAttachments.PRIZMOD.get()).hasInBox(first.id()),"Both records exchange together");
        h.assertTrue(b.getData(ModAttachments.PRIZMOD.get()).findInBox(first.id()).orElseThrow().progress().awakenedById().equals(a.getUUID().toString()),"Historical awakener is retained");
        h.assertFalse(PrizmodTrades.isTrading(a),"Completed exchange releases the collection lock");
        action(b,C2SPrizmodTrade.CONFIRM,session,2,C2SPrizmodTrade.NONE);
        h.assertTrue(a.getData(ModAttachments.PRIZMOD.get()).getBox().size()==1 &&b.getData(ModAttachments.PRIZMOD.get()).getBox().size()==1,"Replayed confirmations cannot duplicate records");
        a.containerMenu=a.inventoryMenu;b.containerMenu=b.inventoryMenu;h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void closingMenuOrLeavingRangeCancelsWithoutMovingEitherOffer(GameTestHelper h) {
        var a=player(h);var b=player(h);var first=entry(a,"komainu");var second=entry(b,"spiko");
        var session=PrizmodTrades.invite(a,b).orElseThrow();action(b,C2SPrizmodTrade.ACCEPT,session,0,C2SPrizmodTrade.NONE);
        action(a,C2SPrizmodTrade.OFFER,session,0,first.id());action(b,C2SPrizmodTrade.OFFER,session,1,second.id());
        b.setPos(b.getX()+20,b.getY(),b.getZ());
        action(a,C2SPrizmodTrade.READY,session,2,C2SPrizmodTrade.NONE);
        h.assertFalse(PrizmodTrades.isTrading(a) ||PrizmodTrades.isTrading(b),"Leaving the eight-block range cancels both sides");
        h.assertTrue(a.getData(ModAttachments.PRIZMOD.get()).hasInBox(first.id()) &&b.getData(ModAttachments.PRIZMOD.get()).hasInBox(second.id()),"Original ownership remains intact");
        b.setPos(a.position());session=PrizmodTrades.invite(a,b).orElseThrow();action(b,C2SPrizmodTrade.ACCEPT,session,0,C2SPrizmodTrade.NONE);
        b.containerMenu=b.inventoryMenu;action(a,C2SPrizmodTrade.READY,session,0,C2SPrizmodTrade.NONE);
        h.assertFalse(PrizmodTrades.isTrading(a),"Closing the other menu cancels the session");
        a.containerMenu=a.inventoryMenu;h.succeed();
    }
    @GameTest(template="raid_arena",timeoutTicks=100)
    public static void invitationRejectsDistantPlayersAndAcceptsTheEightBlockBoundary(GameTestHelper h) {
        var a=player(h);var b=player(h);
        b.setPos(a.getX()+8.01,a.getY(),a.getZ());
        h.assertTrue(PrizmodTrades.invite(a,b).isEmpty(),"Players outside eight blocks cannot be invited");
        b.setPos(a.getX()+8,a.getY(),a.getZ());
        var session=PrizmodTrades.invite(a,b).orElseThrow();
        action(a,C2SPrizmodTrade.CANCEL,session,0,C2SPrizmodTrade.NONE);
        a.containerMenu=a.inventoryMenu;b.containerMenu=b.inventoryMenu;h.succeed();
    }

}
