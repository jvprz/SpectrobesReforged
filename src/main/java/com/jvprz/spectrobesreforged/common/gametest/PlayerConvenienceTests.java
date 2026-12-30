package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.item.MineralPouchItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.prizmod.menu.PrizmodMenu;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.PrizmodTrades;
import com.jvprz.spectrobesreforged.common.feature.prizmod.trade.TradeOffers;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.network.C2SFeedSpectrobe;
import com.jvprz.spectrobesreforged.common.network.C2SPrizmodTrade;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModItems;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Favorites, the quick team switch and the mineral pouch. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class PlayerConvenienceTests {

    private static final String ACTIVE = SaveKeys.ACTIVE_MEMBER;

    private static ServerPlayer player(GameTestHelper h, String name) {
        var p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        p.setGameMode(GameType.SURVIVAL);
        p.setHealth(20);
        var pos = h.absolutePos(new BlockPos(10, 2, 10));
        p.setPos(pos.getX(), pos.getY(), pos.getZ());
        p.getInventory().setItem(0, new ItemStack(ModItems.WHITE_PRIZMOD.get()));
        p.containerMenu = new PrizmodMenu(1, p.getInventory());
        return p;
    }

    private static SpectrobeEntry child(ServerPlayer p, String species) {
        var definition = SpectrobeSpeciesRegistry.getByKey(species);
        int hp = definition.stats().hp().base();
        var e = new SpectrobeEntry(UUID.randomUUID(), species, 0, "CHILD", 1, hp, hp,
            definition.stats().attack().base(), definition.stats().defense().base(), 0, 0, 0, 0);
        p.getData(ModAttachments.PRIZMOD.get()).addToBox(e);
        return e;
    }

    @GameTest(template = "raid_arena", timeoutTicks = 100)
    public static void aFavoriteCannotBeTradedOrHaveItsPageDeleted(GameTestHelper h) {
        var a = player(h, "FavoriteOwner");
        var b = player(h, "FavoritePartner");
        var first = child(a, "komainu");
        var second = child(b, "spiko");
        var data = a.getData(ModAttachments.PRIZMOD.get());
        data.layout().toggleFavorite(first.id());
        h.assertTrue(data.isFavorite(first.id()), "The star is set");

        var session = PrizmodTrades.invite(a, b).orElseThrow();
        PrizmodTrades.handle(b, new C2SPrizmodTrade(C2SPrizmodTrade.ACCEPT, C2SPrizmodTrade.NONE, session, 0, C2SPrizmodTrade.NONE));
        PrizmodTrades.handle(b, new C2SPrizmodTrade(C2SPrizmodTrade.OFFER, C2SPrizmodTrade.NONE, session, 0, second.id()));
        PrizmodTrades.handle(a, new C2SPrizmodTrade(C2SPrizmodTrade.OFFER, C2SPrizmodTrade.NONE, session, 1, first.id()));
        // The favorite was refused, so the offers are still at revision 1 with one side empty: nothing can confirm.
        for (var p : List.of(a, b)) PrizmodTrades.handle(p, new C2SPrizmodTrade(C2SPrizmodTrade.READY, C2SPrizmodTrade.NONE, session, 1, C2SPrizmodTrade.NONE));
        for (var p : List.of(a, b)) PrizmodTrades.handle(p, new C2SPrizmodTrade(C2SPrizmodTrade.CONFIRM, C2SPrizmodTrade.NONE, session, 1, C2SPrizmodTrade.NONE));
        h.assertTrue(data.hasInBox(first.id()) && b.getData(ModAttachments.PRIZMOD.get()).hasInBox(second.id()),
            "The favorite stays with its owner");
        h.assertFalse(TradeOffers.exchange(data, b.getData(ModAttachments.PRIZMOD.get()), first, second),
            "The exchange itself refuses a favorite as well");
        PrizmodTrades.handle(a, new C2SPrizmodTrade(C2SPrizmodTrade.CANCEL, C2SPrizmodTrade.NONE, session, 0, C2SPrizmodTrade.NONE));

        var layout = data.layout();
        h.assertTrue(layout.create(), "A second page");
        h.assertTrue(layout.move(List.of(first.id()), com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodLayout.PAGE_SIZE, null), "The favorite moves to it");
        h.assertFalse(layout.delete(1), "Its page cannot be deleted");
        h.assertTrue(data.findAnywhere(first.id()).isPresent(), "The favorite is still in the collection");
        a.containerMenu = a.inventoryMenu;
        b.containerMenu = b.inventoryMenu;
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void theQuickSwitchSendsOutTheNextMemberAbleToFight(GameTestHelper h) {
        var p = player(h, "SwitchTester");
        p.containerMenu = p.inventoryMenu;
        var team = p.getData(ModAttachments.PRIZMOD.get());
        var lead = new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 5, 120, 120, 150, 80, 0, 0, 0, 0);
        var fainted = new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 5, 120, 0, 150, 80, 0, 0, 0, 0);
        var reserve = new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 5, 120, 120, 150, 80, 0, 0, 0, 0);
        team.setTeamSlot(0, lead);
        team.setTeamSlot(1, fainted);
        team.setTeamSlot(3, reserve);

        TeamDeploy.switchNext(p);
        h.assertTrue(PlayerState.of(p).activeMember().equals(lead.id()), "With nobody out, the first able member comes out");
        TeamDeploy.switchNext(p);
        h.assertTrue(PlayerState.of(p).activeMember().equals(reserve.id()), "The fainted member is skipped");
        TeamDeploy.switchNext(p);
        h.assertTrue(PlayerState.of(p).activeMember().equals(lead.id()), "It wraps around the team");
        team.setTeamSlot(3, null);
        TeamDeploy.switchNext(p);
        h.assertTrue(PlayerState.of(p).activeMember().equals(lead.id()), "The only able member stays out");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void thePouchHoldsMineralsOnly(GameTestHelper h) {
        var pouch = new ItemStack(ModItems.MINERAL_POUCH.get());
        var mineral = new ItemStack(ModMineralLoot.ELEMENTALS.get("coronium_c").get(), 10);
        h.assertTrue(MineralPouchItem.insert(pouch, mineral) == 10 && mineral.isEmpty(), "Minerals go in");
        var dirt = new ItemStack(Items.DIRT, 5);
        h.assertTrue(MineralPouchItem.insert(pouch, dirt) == 0 && dirt.getCount() == 5, "Other items stay out");
        var fossil = new ItemStack(ModItems.KOMAINU_FOSSIL.get());
        h.assertTrue(MineralPouchItem.insert(pouch, fossil) == 0, "Fossils are not minerals");
        for (int i = 0; i < 4; i++) MineralPouchItem.insert(pouch, new ItemStack(ModMineralLoot.ELEMENTALS.get("coronium_c").get(), 64));
        h.assertTrue(MineralPouchItem.used(pouch) == MineralPouchItem.CAPACITY, "It holds four stacks and no more");
        h.assertTrue(MineralPouchItem.items(pouch).stream().allMatch(s -> s.getCount() <= s.getMaxStackSize()),
            "Its stacks never go over the normal stack size");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void thePrizmodFeedsFromThePouch(GameTestHelper h) {
        var p = player(h, "PouchFeeder");
        var e = child(p, "komainu");
        var item = ModMineralLoot.ELEMENTALS.get("coronium_c").get();
        var pouch = new ItemStack(ModItems.MINERAL_POUCH.get());
        MineralPouchItem.insert(pouch, new ItemStack(item, 3));
        p.getInventory().setItem(1, pouch);
        int id = BuiltInRegistries.ITEM.getId(item);

        C2SFeedSpectrobe.handle(new C2SFeedSpectrobe(e.id(), 1, 5, id), p);
        C2SFeedSpectrobe.handle(new C2SFeedSpectrobe(e.id(), 1, 0, id + 1), p);
        h.assertTrue(MineralPouchItem.used(p.getInventory().getItem(1)) == 3, "Forged requests feed nothing");
        C2SFeedSpectrobe.handle(new C2SFeedSpectrobe(e.id(), 1, 0, id), p);
        var held = MineralPouchItem.items(p.getInventory().getItem(1));
        h.assertTrue(held.size() == 1 && held.getFirst().getCount() == 2, "Exactly one mineral leaves the pouch");
        h.assertTrue(p.getData(ModAttachments.PRIZMOD.get()).findAnywhere(e.id()).orElseThrow().xp() > 0, "The Spectrobe was fed");
        p.containerMenu = p.inventoryMenu;
        h.succeed();
    }
}
