package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.prizmod.logic.SpectrobeEvolution;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The team: the send-out key toggles the selected member, and a vortex raid sends out the first one able to fight. */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class TeamDeployTests {

    private static final String ACTIVE = "SpectrobesActiveSpikan";

    private static ServerPlayer player(GameTestHelper h) {
        var p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), new GameProfile(UUID.randomUUID(), "TeamTester"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), "TeamConnection")).connection;
        var at = h.absolutePos(new BlockPos(1, 2, 1));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        return p;
    }

    private static SpectrobeEntry spikan(int hpCur) {
        return new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 5, 120, hpCur, 150, 80, 0, 0, 0, 0);
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void aRaidSendsOutTheFirstTeamMemberAbleToFight(GameTestHelper h) {
        var p = player(h);
        var team = p.getData(ModAttachments.PRIZMOD.get());
        var fainted = spikan(0);
        var ready = spikan(120);
        var reserve = spikan(120);
        team.setTeamSlot(0, fainted);
        team.setTeamSlot(2, ready);
        team.setTeamSlot(4, reserve);

        TeamCombat.deployLead(p);
        h.assertTrue(p.getPersistentData().hasUUID(ACTIVE), "Someone comes out");
        h.assertTrue(p.getPersistentData().getUUID(ACTIVE).equals(ready.id()), "A fainted first slot is skipped: the next able member comes out");

        TeamCombat.toggle(p, 4, reserve.id());
        h.assertTrue(p.getPersistentData().getUUID(ACTIVE).equals(reserve.id()), "The key sends out the selected member instead");
        TeamCombat.deployLead(p);
        h.assertTrue(p.getPersistentData().getUUID(ACTIVE).equals(ready.id()), "A new raid brings back the first able member");

        TeamCombat.toggle(p, 2, ready.id());
        h.assertFalse(p.getPersistentData().hasUUID(ACTIVE), "Pressing it again calls it back");
        TeamCombat.toggle(p, 0, fainted.id());
        h.assertFalse(p.getPersistentData().hasUUID(ACTIVE), "A fainted member cannot come out");
        TeamCombat.toggle(p, 2, reserve.id());
        h.assertFalse(p.getPersistentData().hasUUID(ACTIVE), "A stale request for another slot is ignored");
        h.succeed();
    }

    private static SpectrobeEntry child(String species, int minerals) {
        return new SpectrobeEntry(UUID.randomUUID(), species, 1, "CHILD", 7, 40, 40, 30, 20, minerals, 2, 3, 4);
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void aReadyChildEvolvesIntoTheTeamKeepingItsIdentity(GameTestHelper h) {
        var p = player(h);
        var data = p.getData(ModAttachments.PRIZMOD.get());
        var early = child("spiko", 0);
        data.addToBox(early);
        h.assertTrue(SpectrobeEvolution.evolve(p, early.id()) == SpectrobeEvolution.Result.NOT_READY, "Without its minerals it cannot evolve");

        var komainu = child("komainu", 99);
        data.addToBox(komainu);
        h.assertTrue(SpectrobeEvolution.evolve(p, komainu.id()) == SpectrobeEvolution.Result.NOT_PLAYABLE, "A line whose Adult is not playable yet does not evolve");

        var spiko = child("spiko", 3);
        data.addToBox(spiko);
        for (int i = 0; i < 6; i++) data.setTeamSlot(i, spikan(100));
        h.assertTrue(SpectrobeEvolution.evolve(p, spiko.id()) == SpectrobeEvolution.Result.TEAM_FULL, "A full team blocks it");
        data.setTeamSlot(3, null);

        h.assertTrue(SpectrobeEvolution.evolve(p, spiko.id()) == SpectrobeEvolution.Result.EVOLVED, "Ready and with room: it evolves");
        var adult = data.getTeamSlot(3).orElse(null);
        h.assertTrue(adult != null && adult.id().equals(spiko.id()) && adult.species().equals("spikan") && !adult.isChild(),
            "It becomes Spikan in the free team slot with the same identity");
        h.assertTrue(adult.level() == 7 && adult.color() == 1 && adult.mineralAtkBonus() == 3 && adult.hpCur() == adult.hp(),
            "It keeps level, color and bonuses, and starts at full health");
        h.assertFalse(data.hasInBox(spiko.id()), "It leaves the box");
        h.succeed();
    }

    @GameTest(template = "server_smoke", timeoutTicks = 60)
    public static void customPartsAreWornOneAtATimeAndNeverLost(GameTestHelper h) {
        var p = player(h);
        var data = p.getData(ModAttachments.PRIZMOD.get());
        var adult = spikan(120);
        data.setTeamSlot(0, adult);
        var loot = com.jvprz.spectrobesreforged.common.registry.ModMineralLoot.LOOT;
        p.getInventory().add(new net.minecraft.world.item.ItemStack(loot.get("spincher").get()));
        p.getInventory().add(new net.minecraft.world.item.ItemStack(loot.get("spinker").get()));

        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.equip(p, adult.id(), "spincher"), "It puts on Spincher");
        h.assertTrue(worn(data, adult).equals("spincher") && count(p, "spincher") == 0, "Spincher leaves the inventory");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.equip(p, adult.id(), "spinker"), "It swaps to Spinker");
        h.assertTrue(worn(data, adult).equals("spinker") && count(p, "spincher") == 1 && count(p, "spinker") == 0, "Spincher comes back");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.equip(p, adult.id(), ""), "It takes the part off");
        h.assertTrue(worn(data, adult).isEmpty() && count(p, "spinker") == 1, "Spinker comes back too");
        h.assertFalse(com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.equip(p, adult.id(), "spinker") &&
            com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment.equip(p, adult.id(), "spinker"), "The same part twice changes nothing");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.CustomParts.model(worn(data, adult)) == 2, "Spinker uses the defense model");

        var stone = new net.minecraft.world.item.ItemStack(loot.get("mystery_stone_skull").get());
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationSpecimen.accepts(stone), "The excavation table takes mystery stones");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationSpecimen.candidates(stone).equals(java.util.List.of("spincher", "spinker")),
            "The skull holds the parts of playable Adults");
        var plate = (com.jvprz.spectrobesreforged.common.content.item.MysteryStoneItem) loot.get("mystery_stone_plate").get();
        int minerals = plate.contents(h.getLevel().random).stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
        h.assertTrue(minerals == 5, "The plate opens into five common minerals (" + minerals + ")");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMasks.get("mystery_stone_plate") != null, "Each stone has its excavation shape");
        h.assertTrue(com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMasks.get("spincher") != null &&
            com.jvprz.spectrobesreforged.common.feature.excavation.ExcavationMasks.get("spinker") != null, "Each part has its excavation shape");
        h.succeed();
    }

    private static String worn(com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData data, SpectrobeEntry entry) {
        return data.getTeamView().stream().filter(e -> e != null && e.id().equals(entry.id())).findFirst().orElseThrow().progress().part();
    }

    private static int count(ServerPlayer p, String item) {
        int total = 0;
        for (var stack : p.getInventory().items)
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(item)) total += stack.getCount();
        return total;
    }

    @GameTest(template = "server_smoke", timeoutTicks = 120)
    public static void evolvingGlowsWhiteFlashesIntoTheAdultAndEnds(GameTestHelper h) {
        int flash = com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.FLASH,
            end = com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.END;
        h.assertTrue(com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.glow(0, 0) == 0 &&
            com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.glow(flash, 0) == 1 &&
            com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.glow(end, 0) == 0, "The glow rises to full white at the flash, then fades");
        var p = player(h);
        var child = child("spiko", 3);
        var at = h.absolutePos(new BlockPos(2, 2, 2));
        com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow.start(p, child, "spikan", net.minecraft.world.phys.Vec3.atBottomCenterOf(at));
        var area = new net.minecraft.world.phys.AABB(at).inflate(3);
        java.util.function.Supplier<java.util.List<com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity>> mobs = () ->
            h.getLevel().getEntitiesOfClass(com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity.class, area, m -> m.isAlive());
        h.runAfterDelay(10, () -> {
            var mob = mobs.get();
            h.assertTrue(mob.size() == 1 && mob.getFirst().getSpeciesKey().equals("spiko") && mob.getFirst().evolutionTicks() > 0,
                "The Child glows before the flash");
            h.runAfterDelay(flash - 8, () -> {
                var adult = mobs.get();
                h.assertTrue(adult.size() == 1 && adult.getFirst().getSpeciesKey().equals("spikan"), "At the flash it becomes the Adult");
                h.runAfterDelay(end - flash + 2, () -> {
                    h.assertTrue(mobs.get().isEmpty(), "The scene ends and leaves nothing behind");
                    h.succeed();
                });
            });
        });
    }
}
