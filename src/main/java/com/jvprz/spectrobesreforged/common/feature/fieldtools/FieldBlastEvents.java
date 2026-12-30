package com.jvprz.spectrobesreforged.common.feature.fieldtools;

import com.jvprz.spectrobesreforged.common.registry.ModAttachments;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import com.jvprz.spectrobesreforged.SpectrobesReforged;
import com.jvprz.spectrobesreforged.common.feature.scanner.ScanTargets;
import com.jvprz.spectrobesreforged.common.registry.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;

@EventBusSubscriber(modid = SpectrobesReforged.MODID)
public final class FieldBlastEvents {

    private FieldBlastEvents() {}

    /** Marks this primed TNT as a field blast charge placed by this player. */
    public static void mark(Entity charge, UUID owner) {
        charge.setData(ModAttachments.FIELD_BLAST.get(), owner);
    }

    public static boolean isCharge(Entity entity) {
        return entity.hasData(ModAttachments.FIELD_BLAST.get());
    }

    /** Who placed this charge, or null if it is not one. */
    @Nullable
    public static UUID owner(Entity entity) {
        return isCharge(entity) ? entity.getData(ModAttachments.FIELD_BLAST.get()) : null;
    }

    /** Charges armed by an older version kept the mark in their persistent data. */
    @SubscribeEvent
    public static void migrate(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.item.PrimedTnt charge)) return;
        var legacy = charge.getPersistentData();
        if (!legacy.getBoolean("SpectrobesFieldBlast")) return;
        mark(charge, legacy.hasUUID("FieldBlastOwner") ? legacy.getUUID("FieldBlastOwner") : new UUID(0, 0));
        legacy.remove("SpectrobesFieldBlast");
        legacy.remove("FieldBlastOwner");
    }

    /** An armed charge left alone beeps every second, faster in its last five seconds, and then goes off. */
    @SubscribeEvent
    public static void beep(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.item.PrimedTnt charge) || charge.level().isClientSide ||
            !isCharge(charge)) return;
        int fuse = charge.getFuse();
        boolean last = fuse <= 100;
        if (fuse > 0 && fuse % (last ? 5 : 20) == 0) charge.level().playSound(null, charge.blockPosition(),
            ModSounds.fieldTool("blast_arm"), net.minecraft.sounds.SoundSource.BLOCKS,
            last ? .5F : .3F, last ? 1.4F : 1F);
    }

    @SubscribeEvent
    public static void detonate(ExplosionEvent.Detonate event) {
        var source = event.getExplosion().getDirectSourceEntity();
        if (
            source == null ||
            !isCharge(source) ||
            !(event.getLevel() instanceof ServerLevel level)
        ) return;
        UUID owner = owner(source);
        ServerPlayer player =
            source instanceof net.minecraft.world.entity.item.PrimedTnt tnt &&
            tnt.getOwner() instanceof ServerPlayer online
                ? online
                : level.getServer().getPlayerList().getPlayer(owner);
        if (player == null || player.isRemoved() || player.level() != level) {
            event.getAffectedBlocks().clear();
            event.getAffectedEntities().clear();
            return;
        }
        var tool = Items.IRON_PICKAXE.getDefaultInstance();
        var iterator = event.getAffectedBlocks().iterator();
        while (iterator.hasNext()) {
            var pos = iterator.next();
            if (pos.getCenter().distanceToSqr(source.position()) > 6.25 || !FieldTools.canBreak(player, pos, tool)) {
                iterator.remove();
                continue;
            }
            if (ScanTargets.kind(level.getBlockState(pos)) == null) continue;
            iterator.remove(); // This deposit is resolved once here, never by vanilla explosion loot.
            var raw = FieldTools.specimen(player, pos);
            if (!level.destroyBlock(pos, false, player)) continue;
            if (level.random.nextBoolean()) FieldTools.drop(
                player,
                pos,
                FieldTools.clean(raw, 40 + level.random.nextInt(41))
            );
        }
    }
}
