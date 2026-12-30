package com.jvprz.spectrobesreforged.common.feature.spectrobe.parts;

import com.jvprz.spectrobesreforged.common.content.entity.krawl.KrawlEntity;
import com.jvprz.spectrobesreforged.common.content.entity.spectrobe.SpectrobeEntity;
import com.jvprz.spectrobesreforged.common.content.item.CustomPartItem;
import com.jvprz.spectrobesreforged.common.feature.prizmod.PrizmodSync;
import com.jvprz.spectrobesreforged.common.feature.spectrobe.data.SaveKeys;
import com.jvprz.spectrobesreforged.common.feature.vortex.VortexEncounters;
import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import com.jvprz.spectrobesreforged.common.registry.ModMineralLoot;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Puts a custom part from the player's inventory on a team member, or takes it off. The part a Spectrobe wore
 * before always goes back to the player, so parts are never lost. In play, the owner right-clicks the Spectrobe
 * that is out with a part in hand, or sneaks and right-clicks with an empty hand to take it off, out of combat.
 */
public final class PartEquipment {

    private PartEquipment() {}

    /** {@code partId} empty takes the current part off. Returns whether anything changed. */
    public static boolean equip(ServerPlayer player, UUID spectrobe, String partId) {
        var data = player.getData(ModAttachments.PRIZMOD.get());
        var entry = data.getTeamView().stream().filter(e -> e != null && e.id().equals(spectrobe)).findFirst().orElse(null);
        if (entry == null || entry.isChild()) return false;
        String worn = entry.progress().part();
        if (partId.equals(worn)) return false;
        if (!partId.isEmpty()) {
            if (!CustomParts.fits(partId, entry.species())) return false;
            int slot = find(player, partId);
            if (slot < 0) return false;
            player.getInventory().getItem(slot).shrink(1);
        }
        if (!worn.isEmpty() && ModMineralLoot.LOOT.containsKey(worn)) {
            var back = new ItemStack(ModMineralLoot.LOOT.get(worn).get());
            if (!player.getInventory().add(back)) player.drop(back, false);
        }
        data.replaceEntry(entry.id(), entry.withProgress(entry.progress().withPart(partId)));
        PrizmodSync.sync(player, data);
        return true;
    }

    /** No changing parts during a raid or with Krawl around. */
    public static boolean inCombat(ServerPlayer player) {
        return VortexEncounters.inActiveRaid(player) ||
            !player.serverLevel().getEntitiesOfClass(KrawlEntity.class,
                player.getBoundingBox().inflate(16), net.minecraft.world.entity.LivingEntity::isAlive).isEmpty();
    }

    /**
     * The owner right-clicked the Spectrobe that is out: with a fitting part in hand it puts it on at once, with an
     * empty hand while sneaking it takes the current one off. Returns whether the click was used.
     */
    public static boolean interact(ServerPlayer player, SpectrobeEntity mob, ItemStack held) {
        if (!mob.isFromPrizmod() || mob.getOwner().orElse(null) != player) return false;
        String partId;
        if (held.getItem() instanceof CustomPartItem item && item.part() != null) partId = item.part().id();
        else if (held.isEmpty() && player.isShiftKeyDown()) partId = "";
        else return false;
        var name = net.minecraft.network.chat.Component.translatable("spectrobesreforged.spectrobe." + mob.getSpeciesKey());
        if (!partId.isEmpty() && !CustomParts.fits(partId, mob.getSpeciesKey())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("spectrobesreforged.part.wrong", name), true);
            return true;
        }
        if (inCombat(player)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("spectrobesreforged.part.combat"), true);
            player.playNotifySound(net.minecraft.sounds.SoundEvents.NOTE_BLOCK_BASS.value(), net.minecraft.sounds.SoundSource.NEUTRAL, .6F, .7F);
            return true;
        }
        if (!equip(player, mob.entryId(), partId)) return true;
        // The new part shows at once, in a burst of light.
        mob.setPart(CustomParts.model(partId));
        var level = player.serverLevel();
        double y = mob.getY() + mob.getBbHeight() * .5;
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, mob.getX(), y, mob.getZ(), 24, .4, .5, .4, .12);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, mob.getX(), y, mob.getZ(), 16, .5, .6, .5, .2);
        level.playSound(null, mob.blockPosition(), ModSounds.sfx("spectrobe.part"), net.minecraft.sounds.SoundSource.NEUTRAL, 1F, partId.isEmpty() ? .85F : 1.1F);
        player.displayClientMessage(partId.isEmpty()
            ? net.minecraft.network.chat.Component.translatable("spectrobesreforged.part.removed", name)
            : net.minecraft.network.chat.Component.translatable("spectrobesreforged.part.equipped", name,
                net.minecraft.network.chat.Component.translatable(CustomParts.byId(partId).formKey())), true);
        return true;
    }

    private static int find(ServerPlayer player, String partId) {
        var inventory = player.getInventory();
        // The part in hand goes first.
        var held = player.getMainHandItem();
        if (held.getItem() instanceof CustomPartItem item && item.part() != null && item.part().id().equals(partId)) return inventory.selected;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.getItem() instanceof CustomPartItem item && item.part() != null && item.part().id().equals(partId)) return i;
        }
        return -1;
    }
}
