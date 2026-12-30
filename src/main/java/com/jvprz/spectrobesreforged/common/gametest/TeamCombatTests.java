package com.jvprz.spectrobesreforged.common.gametest;

import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.PlayerState;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.TeamCombat;
import com.jvprz.spectrobesreforged.common.feature.krawl.KrawlRegistry;
import com.jvprz.spectrobesreforged.common.feature.krawl.factory.KrawlFactory;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.parts.PartEquipment;
import com.jvprz.spectrobesreforged.common.feature.team.AbilityCharge;
import com.jvprz.spectrobesreforged.common.feature.team.TeamDeploy;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModEntities;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The deployed Spectrobe fights Krawl on its own; R unleashes its ability, which then recharges.
 * Runs in its own batch, since it puts a real player in the level.
 */
@GameTestHolder(SpectrobesReforged.MODID)
@PrefixGameTestTemplate(false)
public final class TeamCombatTests {

    @GameTest(template = "raid_arena", timeoutTicks = 200, batch = "team_combat")
    public static void itFightsAloneAndRUnleashesTheAbility(GameTestHelper h) {
        var level = h.getLevel();
        var p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "Commander"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CommanderConnection")).connection;
        var at = h.absolutePos(new BlockPos(12, 2, 12));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        level.addFreshEntity(p);

        var entry = new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 10, 200, 200, 250, 100, 0, 0, 0, 0);
        p.getData(ModAttachments.PRIZMOD.get()).setTeamSlot(0, entry);
        var spikan = ModEntities.SPECTROBE.get().create(level);
        spikan.setSpeciesKey("spikan");
        spikan.setStage(SpectrobeStage.ADULT);
        spikan.setOwner(p);
        spikan.refreshDimensions();
        spikan.linkToPrizmod(entry.id(), null, false);
        spikan.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        spikan.setHealth(200);
        spikan.moveTo(at.getX() + 2.5, at.getY(), at.getZ() + .5, 0, 0);
        level.addFreshEntity(spikan);
        PlayerState.of(p).setActiveMember(entry.id());
        PlayerState.of(p).setDeployedFighter(spikan.getUUID());

        var krawl = KrawlFactory.create(level, KrawlRegistry.getByKey("blova"));
        krawl.moveTo(at.getX() + 4.5, at.getY(), at.getZ() + .5, 0, 0);
        krawl.setNoAi(true);
        level.addFreshEntity(krawl);
        float full = krawl.getHealth();

        h.runAfterDelay(40, () -> {
            h.assertTrue(krawl.getHealth() < full, "It attacks nearby Krawl on its own (" + krawl.getHealth() + "/" + full + ")");
            AbilityCharge.command(p);
            h.assertTrue(spikan.strike() != 2 && AbilityCharge.remaining(p) == AbilityCharge.CHARGE_MAX, "Without charge, R does nothing");
            AbilityCharge.set(p, AbilityCharge.CHARGE_MAX);
            AbilityCharge.command(p);
            h.assertTrue(AbilityCharge.remaining(p) == AbilityCharge.CHARGE_MAX, "Using the ability empties its charge");
            h.runAfterDelay(TeamCombat.CHARGE_TICKS + 12, () -> {
                h.assertTrue(spikan.strike() == 2, "After charging it unleashes the hammerlash");
                int before = AbilityCharge.remaining(p);
                AbilityCharge.command(p);
                h.assertTrue(AbilityCharge.remaining(p) <= before, "While recharging, R does not use it again");
                var spincher = new net.minecraft.world.item.ItemStack(ModMineralLoot.LOOT.get("spikan_attack_upgrade").get());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, spincher);
                PartEquipment.interact(p, spikan, p.getMainHandItem());
                h.assertTrue(spikan.part() == 0 && !p.getMainHandItem().isEmpty(), "With a Krawl around it cannot change its part");
                krawl.discard();
                PartEquipment.interact(p, spikan, p.getMainHandItem());
                h.assertTrue(spikan.part() == 1 && p.getMainHandItem().isEmpty(), "Out of combat a right-click puts Spincher on at once");
                float before2 = spikan.getHealth();
                h.assertFalse(spikan.hurt(level.damageSources().playerAttack(p), 8), "Its owner's attacks never hurt it");
                h.assertTrue(spikan.getHealth() == before2, "Health unchanged by the owner's swing");
                var team = p.getData(ModAttachments.PRIZMOD.get());
                team.replaceEntry(entry.id(), team.getTeamSlot(0).orElseThrow().withHpCur(0));
                TeamDeploy.returnAfterRaid(p);
                h.assertFalse(PlayerState.of(p).activeMember() != null, "When the raid ends it goes back into the Prizmod");
                h.assertTrue(team.getTeamSlot(0).orElseThrow().isDead(), "Winning does not heal or revive the team");
                krawl.discard();
                spikan.discard();
                p.discard();
                h.succeed();
            });
        });
    }

    @GameTest(template = "raid_arena", timeoutTicks = 160, batch = "team_targets")
    public static void krawlGoAfterTheSpectrobeThatIsOut(GameTestHelper h) {
        var level = h.getLevel();
        var p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "Bait"), ClientInformation.createDefault());
        p.connection = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "BaitConnection")).connection;
        var at = h.absolutePos(new BlockPos(2, 2, 12));
        p.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        level.addFreshEntity(p);
        var entry = new SpectrobeEntry(UUID.randomUUID(), "spikan", 0, "ADULT", 10, 200, 200, 250, 100, 0, 0, 0, 0);
        p.getData(ModAttachments.PRIZMOD.get()).setTeamSlot(0, entry);
        var spikan = ModEntities.SPECTROBE.get().create(level);
        spikan.setSpeciesKey("spikan");
        spikan.setStage(SpectrobeStage.ADULT);
        spikan.setOwner(p);
        spikan.linkToPrizmod(entry.id(), p.getUUID(), false);
        var near = h.absolutePos(new BlockPos(17, 2, 12));
        spikan.moveTo(near.getX() + .5, near.getY(), near.getZ() + .5, 0, 0);
        level.addFreshEntity(spikan);
        PlayerState.of(p).setActiveMember(entry.id());
        PlayerState.of(p).setDeployedFighter(spikan.getUUID());
        var krawl = KrawlFactory.create(level, KrawlRegistry.getByKey("blova"));
        krawl.moveTo(near.getX() + 3.5, near.getY(), near.getZ() + .5, 0, 0);
        level.addFreshEntity(krawl);
        h.runAfterDelay(60, () -> {
            h.assertTrue(krawl.getTarget() == spikan, "The Krawl targets the nearer Spectrobe, not only players (target: " + krawl.getTarget() + ")");
            krawl.discard();
            spikan.discard();
            p.discard();
            h.succeed();
        });
    }
}
