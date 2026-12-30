package com.jvprz.spectrobesreforged.common.feature.prizmod.logic;

import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.EvolutionShow;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.PrizmodData;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeStage;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.registry.SpectrobeSpeciesRegistry;
import com.jvprz.spectrobesreforged.common.feature.training.SpectrobeLevels;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Evolves a Child from the Prizmod into its Adult form: the species' minerals, level and battle requirements
 * must be met, the Adult form must be playable, and it joins the first free team slot keeping its identity,
 * level, quality, color and mineral bonuses.
 */
public final class SpectrobeEvolution {

    public enum Result { EVOLVED, NOT_FOUND, NOT_PLAYABLE, NOT_READY, TEAM_FULL }

    private SpectrobeEvolution() {}

    /** The playable Adult this Child evolves into, or null if its line is not playable yet. */
    public static SpectrobeSpecies adultOf(SpectrobeEntry child) {
        if (child == null || !child.isChild()) return null;
        var species = SpectrobeSpeciesRegistry.getByKey(child.species());
        if (species == null || !species.evolution().canEvolve()) return null;
        var adult = SpectrobeSpeciesRegistry.getByKey(species.evolution().to());
        return adult != null && adult.initialStage() == SpectrobeStage.ADULT ? adult : null;
    }

    /** Whether the Child meets every requirement of its species' evolution. */
    public static boolean ready(SpectrobeEntry child) {
        var species = SpectrobeSpeciesRegistry.getByKey(child.species());
        if (species == null) return false;
        var rules = species.evolution();
        return child.mineralsFed() >= rules.mineralsRequired() && child.level() >= rules.levelRequired() &&
            child.battlesWon() >= rules.battlesRequired();
    }

    /** The Adult entry for this Child, keeping its identity, growth and bonuses with the Adult's stats. */
    public static SpectrobeEntry evolved(SpectrobeEntry e, SpectrobeSpecies adult) {
        var stats = adult.stats();
        int lv = e.level(), q = e.excavationQuality();
        int hp = SpectrobeLevels.intrinsic(stats.hp(), lv, q) + e.mineralHpBonus();
        int atk = SpectrobeLevels.intrinsic(stats.attack(), lv, q) + e.mineralAtkBonus();
        int def = SpectrobeLevels.intrinsic(stats.defense(), lv, q) + e.mineralDefBonus();
        return new SpectrobeEntry(e.id(), adult.key(), e.color(), "ADULT", lv, hp, hp, atk, def, 0,
            e.mineralHpBonus(), e.mineralAtkBonus(), e.mineralDefBonus(), e.progress());
    }

    public static Result evolve(ServerPlayer player, UUID id) {
        PrizmodData data = player.getData(ModAttachments.PRIZMOD.get());
        var baby = data.getBabySlot().filter(e -> e.id().equals(id));
        var child = baby.or(() -> data.findInBox(id)).orElse(null);
        if (child == null || !child.isChild()) return Result.NOT_FOUND;
        var adult = adultOf(child);
        var name = Component.translatable("spectrobesreforged.spectrobe." + child.species());
        if (adult == null) return Result.NOT_PLAYABLE;
        if (!ready(child)) {
            player.displayClientMessage(Component.translatable("spectrobesreforged.evolution.not_ready", name), true);
            return Result.NOT_READY;
        }
        int slot = data.getTeamView().indexOf(null);
        if (slot < 0) {
            player.displayClientMessage(Component.translatable("spectrobesreforged.evolution.team_full"), true);
            return Result.TEAM_FULL;
        }
        // The scene plays where the companion stands, or just in front of the player.
        var look = player.getLookAngle().multiply(1, 0, 1);
        var stage = look.lengthSqr() < 1e-4 ? player.position() : player.position().add(look.normalize().scale(2.2));
        for (var mob : player.serverLevel().getEntitiesOfClass(
            SpectrobeEntity.class, player.getBoundingBox().inflate(32),
            m -> m.isFromPrizmod() && m.entryId().equals(id)))
            stage = mob.position();
        if (baby.isPresent()) {
            data.setBabySlot(null);
            SpectrobeManager.despawnBabyEverywhere(player.server, player);
        } else {
            data.removeFromBox(id);
            data.layout().synchronize(data.getBox());
        }
        data.setTeamSlot(slot, evolved(child, adult));
        data.recordDiscoveries();
        PrizmodSync.sync(player, data);
        player.closeContainer();
        EvolutionShow.start(player, child, adult.key(), stage);
        player.displayClientMessage(Component.translatable("spectrobesreforged.evolution.done", name,
            Component.translatable("spectrobesreforged.spectrobe." + adult.key())), true);
        return Result.EVOLVED;
    }
}
