package com.jvprz.spectrobesreforged.common.feature.incubator.logic;

import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.prizmod.data.SpectrobeEntry;
import com.jvprz.spectrobesreforged.common.feature.progression.ModProgression;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SpectrobeSpecies;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Hands a freshly awakened Spectrobe to its owner: into the Prizmod, with its progress and a message. */
public final class IncubatorDelivery {

    /** Farther than this (or in another dimension) the owner gets a notice with the incubator's position. */
    private static final double NOTICE_DISTANCE = 16;

    private IncubatorDelivery() {}

    /**
     * Creates the Spectrobe awakened from this fossil and adds it to the owner's Prizmod: the baby slot first, or
     * storage if that slot is taken. The fossil is not touched; the incubator consumes it afterwards.
     */
    public static SpectrobeEntry award(ServerPlayer player, SpectrobeSpecies species, int color, ItemStack fossil) {
        var entry = AwakenedSpectrobes.create(species, color, fossil);
        entry = entry.withProgress(entry.progress().withAwakener(player.getUUID(), player.getGameProfile().getName()));
        var prizmod = player.getData(ModAttachments.PRIZMOD.get());
        if (prizmod.getBabySlot().isEmpty()) prizmod.setBabySlot(entry);
        else prizmod.addToBox(entry);
        // Keep the excavation crown attached to this individual after consuming its fossil.
        if (AwakenedSpectrobes.crowned(fossil)) {
            var excavation = player.getData(ModAttachments.EXCAVATION.get());
            excavation.rememberCrown(entry.id());
            player.setData(ModAttachments.EXCAVATION.get(), excavation);
        }
        PrizmodSync.sync(player);
        ModProgression.awakened(player, species.key());
        if (entry.crowned()) ModProgression.award(player, "crowned_awakening");
        return entry;
    }

    /** Tells the owner what awakened: in chat if they are nearby, or with the incubator's position if away. */
    public static void announce(ServerPlayer player, ServerLevel level, BlockPos pos, Vec3 center, SpectrobeSpecies species, int color) {
        Component name = Component.translatableWithFallback(
            "spectrobesreforged.spectrobe." + species.key(),
            AwakenedSpectrobes.fallbackName(species.key())
        );
        boolean away = player.serverLevel() != level || player.distanceToSqr(center) > NOTICE_DISTANCE * NOTICE_DISTANCE;
        if (!away) {
            player.displayClientMessage(Component.translatable("message.spectrobesreforged.incubator.awakened", name, color), false);
            return;
        }
        Component where = player.serverLevel() == level
            ? Component.translatable("message.spectrobesreforged.incubator.position", pos.getX(), pos.getY(), pos.getZ())
            : Component.translatable(
                "message.spectrobesreforged.incubator.position_dimension",
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                level.dimension().location().toString()
            );
        player.displayClientMessage(
            Component.translatable("message.spectrobesreforged.incubator.finished_away", name, where).withStyle(ChatFormatting.AQUA),
            false
        );
        player.playNotifySound(ModSounds.AWAKENING_COMPLETE.get(), SoundSource.BLOCKS, .8F, 1F);
    }
}
